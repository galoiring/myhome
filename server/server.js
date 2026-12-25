#!/usr/bin/env node
/*
 * hb-dashboard — tiny local dashboard backend for Homebridge (insecure-mode
 * HAP API). Zero npm dependencies. LAN use only — do not expose to the
 * internet: HAP_PIN below grants full control of every paired accessory.
 */
const http = require('http');
const https = require('https');
const fs = require('fs');
const path = require('path');
const { spawn, execFile } = require('child_process');
const { URL } = require('url');
const zlib = require('zlib');

const LISTEN_PORT = process.env.PORT || 8090;
const HAP_HOST = process.env.HAP_HOST || '127.0.0.1';
const HAP_PORT = process.env.HAP_PORT || 51705;
// Homebridge's insecure-mode setup PIN — the same one shown in the
// Homebridge UI / config.json. There is no safe default; you must set this.
const HAP_PIN = process.env.HAP_PIN;
const SETTINGS_FILE = path.join(__dirname, 'settings.json');

if (!HAP_PIN) {
  console.error('HAP_PIN environment variable is required (your Homebridge insecure-mode PIN).');
  process.exit(1);
}

// example coordinates — override via WEATHER_LAT/WEATHER_LON for your location
const WEATHER_LAT = process.env.WEATHER_LAT || '31.80';
const WEATHER_LON = process.env.WEATHER_LON || '34.65';
const WEATHER_URL =
  `https://api.open-meteo.com/v1/forecast?latitude=${WEATHER_LAT}&longitude=${WEATHER_LON}` +
  '&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m' +
  '&hourly=temperature_2m,weather_code,precipitation_probability' +
  '&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max' +
  // 2 days of hourly so "next 6 hours" still works late in the evening
  '&timezone=auto&forecast_days=2';
let weatherCache = { ts: 0, body: null };

// epoch ms of the last doorbell press (in-memory: a ring is only relevant
// for the next minute, so it doesn't need to survive restarts)
let doorbellRing = 0;

/* ---- on-demand camera snapshot ----
 * The Ring peephole is exposed by Scrypted as a WebRTC (DTLS-SRTP) stream,
 * which the tablet's player can't decode. Instead we grab one JPEG frame
 * server-side with the ffmpeg already inside the Scrypted container
 * (SCRYPTED_DOCKER, default "scrypted") and hand the tablet a plain image —
 * only when asked (ring or tap), so a battery camera isn't drained.
 * The stream lives inside Scrypted, so the host part is forced to loopback. */
const SCRYPTED_DOCKER = process.env.SCRYPTED_DOCKER || 'scrypted';
const SNAP_TTL_MS = 8000;
let snapCache = { url: null, ts: 0, buf: null };
const ACC_TTL_MS = 2000;
let accCache = { ts: 0, status: 0, body: null };

function loopbackRtsp(raw) {
  let u;
  try {
    u = new URL(raw);
  } catch (_) {
    return null;
  }
  if (u.protocol !== 'rtsp:') return null;
  const port = u.port || '554';
  if (!/^\d+$/.test(port)) return null;
  // reconstruct from parsed parts — nothing user-controlled reaches a shell
  // (spawn with an arg array), and the host is pinned to the loopback where
  // the Scrypted rebroadcast actually listens
  return `rtsp://127.0.0.1:${port}${u.pathname}${u.search}`;
}

function grabSnapshot(rtspUrl) {
  return new Promise((resolve, reject) => {
    const args = [
      'exec', SCRYPTED_DOCKER,
      'ffmpeg', '-nostdin', '-loglevel', 'error',
      '-rtsp_transport', 'tcp', '-i', rtspUrl,
      '-frames:v', '1', '-q:v', '4', '-f', 'mjpeg', 'pipe:1',
    ];
    const p = spawn('docker', args);
    const chunks = [];
    let err = '';
    const killer = setTimeout(() => p.kill('SIGKILL'), 20000);
    p.stdout.on('data', (c) => chunks.push(c));
    p.stderr.on('data', (c) => (err += c));
    p.on('error', reject);
    p.on('close', (code) => {
      clearTimeout(killer);
      const buf = Buffer.concat(chunks);
      if (buf.length > 0) resolve(buf);
      else reject(new Error('ffmpeg produced no frame (code ' + code + '): ' + err.slice(0, 200)));
    });
  });
}

/* ---- sensor history: 5-minute samples of temp/humidity/PM2.5, 7-day ring,
   persisted so restarts don't lose the chart data ---- */
const HISTORY_FILE = path.join(__dirname, 'history.json');
const HISTORY_SAMPLE_MS = 5 * 60 * 1000;
const HISTORY_KEEP_MS = 7 * 24 * 3600 * 1000;
// HomeKit characteristic short types -> series kind
const HISTORY_TYPES = { 11: 'temp', 10: 'humidity', C6: 'pm25' };
// Samples are APPENDED to a small log; the full snapshot is only rewritten
// when that log grows past HISTORY_LOG_MAX or once a day. Rewriting the whole
// 200 KB file every 5 minutes was ~60 MB of SD-card writes a day (1.3 GB over
// 18 days, measured) to record a few dozen new numbers.
const HISTORY_LOG = path.join(__dirname, 'history.jsonl');
const HISTORY_LOG_MAX = 1024 * 1024;
const HISTORY_COMPACT_MS = 24 * 3600 * 1000;
let lastCompact = Date.now();
let history = {};
try {
  history = JSON.parse(fs.readFileSync(HISTORY_FILE, 'utf8'));
} catch (_) {
  /* first run */
}
try {
  // samples taken since the last compaction
  for (const line of fs.readFileSync(HISTORY_LOG, 'utf8').split('\n')) {
    if (!line) continue;
    const p = JSON.parse(line);
    (history[p.k] = history[p.k] || []).push([p.t, p.v]);
  }
} catch (_) {
  /* no pending samples */
}
// a crash between "snapshot written" and "log truncated" replays points the
// snapshot already holds, so drop duplicate timestamps on the way in
for (const k of Object.keys(history)) {
  const seen = new Set();
  history[k] = history[k]
    .sort((a, b) => a[0] - b[0])
    .filter((pt) => (seen.has(pt[0]) ? false : seen.add(pt[0])));
}

function appendHistory(points) {
  if (!points.length) return;
  try {
    fs.appendFileSync(
      HISTORY_LOG,
      points.map(([k, t, v]) => JSON.stringify({ t, k, v })).join('\n') + '\n'
    );
  } catch (_) {
    /* disk hiccup — memory copy still fine */
  }
}

function compactHistory() {
  let size = 0;
  try {
    size = fs.statSync(HISTORY_LOG).size;
  } catch (_) {
    /* no log yet */
  }
  if (size < HISTORY_LOG_MAX && Date.now() - lastCompact < HISTORY_COMPACT_MS) return;
  try {
    fs.writeFileSync(HISTORY_FILE + '.tmp', JSON.stringify(history));
    fs.renameSync(HISTORY_FILE + '.tmp', HISTORY_FILE);
    fs.writeFileSync(HISTORY_LOG, ''); // its contents are in the snapshot now
    lastCompact = Date.now();
  } catch (_) {
    /* disk hiccup — memory copy still fine */
  }
}

// HAP may serialize types short ("11") or as full UUIDs — normalize to short
function shortType(t) {
  let s = String(t).toUpperCase();
  const base = '-0000-1000-8000-0026BB765291';
  if (s.endsWith(base)) s = s.slice(0, -base.length);
  s = s.replace(/^0+/, '');
  return s || '0';
}

/* ---- pushed sensors: readings POSTed by things the HAP bridge can't see
   (e.g. a HomePod mini's temp/humidity, forwarded by an Apple Home
   automation running a Shortcut). Served back as synthetic accessories so
   the app's tiles, comfort bands and history need no special casing.
     POST /api/push-sensor  {"name":"Bedroom","temp":23.5,"humidity":48}
     GET  /api/push-sensor?name=Bedroom&temp=23.5&humidity=48
   Readings older than PUSH_STALE_MS drop out (a dead automation should
   read as "sensor gone", not chart a flatline forever). ---- */
const PUSH_FILE = path.join(__dirname, 'push-sensors.json');
// generous window: Apple Home time automations realistically push a handful
// of times a day; the tile should survive the gaps but still clear out if
// the automation dies for good
const PUSH_STALE_MS = 6 * 3600 * 1000;
let pushSensors = {};
try {
  pushSensors = JSON.parse(fs.readFileSync(PUSH_FILE, 'utf8'));
} catch (_) {
  /* first run */
}

function savePushSensors() {
  try {
    fs.writeFileSync(PUSH_FILE + '.tmp', JSON.stringify(pushSensors));
    fs.renameSync(PUSH_FILE + '.tmp', PUSH_FILE);
  } catch (_) {
    /* disk hiccup — memory copy still fine */
  }
}

function syntheticAccessories() {
  const now = Date.now();
  return Object.entries(pushSensors)
    .filter(([, s]) => now - s.ts < PUSH_STALE_MS)
    .map(([name, s], i) => {
      const services = [
        { type: '3E', iid: 1, characteristics: [{ type: '23', iid: 2, value: name, perms: ['pr'], format: 'string' }] },
      ];
      if (typeof s.temp === 'number') {
        services.push({
          type: '8A', iid: 10,
          characteristics: [{ type: '11', iid: 11, value: s.temp, perms: ['pr'], format: 'float' }],
        });
      }
      if (typeof s.humidity === 'number') {
        services.push({
          type: '82', iid: 20,
          characteristics: [{ type: '10', iid: 21, value: s.humidity, perms: ['pr'], format: 'float' }],
        });
      }
      // aid range far above anything Homebridge hands out
      return { aid: 900001 + i, services };
    });
}

async function sampleHistory() {
  let j;
  try {
    const r = await hapRequest('GET', '/accessories');
    j = JSON.parse(r.body);
  } catch (_) {
    return; // HAP briefly unreachable; try again next tick
  }
  const now = Date.now();
  const added = [];
  for (const acc of (j.accessories || []).concat(syntheticAccessories())) {
    let name = 'Accessory ' + acc.aid;
    for (const svc of acc.services || []) {
      if (shortType(svc.type) !== '3E') continue; // AccessoryInformation
      for (const ch of svc.characteristics || []) {
        if (shortType(ch.type) === '23' && typeof ch.value === 'string') name = ch.value;
      }
    }
    // StatusActive false means the bridge can't reach the device behind that
    // service; every value it returns is a filler zero. Recording those made a
    // 22 h purifier outage draw as a confident flat line at 0 instead of a gap,
    // and left a permanently unplugged heater contributing 2000 zeros.
    //
    // Judged per accessory, not just per service: an unreachable heater also
    // exposes a thermostat service, which carries a temperature but NO
    // StatusActive of its own — so skipping only the flagged services still let
    // its 0 °C through under the same series name.
    const flags = (acc.services || [])
      .map((svc) => (svc.characteristics || []).find((c) => shortType(c.type) === '75'))
      .filter(Boolean);
    if (flags.length && flags.every((c) => !c.value)) continue;

    const seen = new Set(); // one sample per kind per accessory
    for (const svc of acc.services || []) {
      const statusActive = (svc.characteristics || [])
        .find((c) => shortType(c.type) === '75');
      if (statusActive && !statusActive.value) continue;
      for (const ch of svc.characteristics || []) {
        const kind = HISTORY_TYPES[shortType(ch.type)];
        if (!kind || seen.has(kind) || typeof ch.value !== 'number') continue;
        seen.add(kind);
        const key = name + '|' + kind;
        const val = Math.round(ch.value * 10) / 10;
        (history[key] = history[key] || []).push([now, val]);
        added.push([key, now, val]);
      }
    }
  }
  for (const k of Object.keys(history)) {
    history[k] = history[k].filter((p) => now - p[0] < HISTORY_KEEP_MS);
    if (!history[k].length) delete history[k];
  }
  appendHistory(added);
  compactHistory();
}
setInterval(sampleHistory, HISTORY_SAMPLE_MS);
setTimeout(sampleHistory, 5000); // first sample shortly after boot

/* ---- Tesla: battery level from TeslaMate running on this same host.

   TeslaMate's own REST companion (TeslaMateApi) is the source, polled over
   plain HTTP so this file keeps its "no npm dependencies" property — the live
   MQTT feed would mean pulling in an mqtt client, which is a lot of machinery
   for one header chip.

   TESLAMATE_URL should point straight at TeslaMateApi, NOT at the Caddy gate
   in front of it (that gate exists to keep the API off the LAN and wants a
   basic-auth password). Container IPs move when the stack is recreated, so
   publish a fixed localhost port for it instead. Absent config = feature off,
   which is what every install that isn't this house wants. ---- */
const TESLAMATE_URL = process.env.TESLAMATE_URL || '';
const TESLAMATE_TOKEN = process.env.TESLAMATE_TOKEN || '';
const TESLAMATE_CAR_ID = process.env.TESLAMATE_CAR_ID || '1';
const TESLA_POLL_MS = 60 * 1000;
let teslaCache = null;

function httpGetJson(target, headers) {
  return new Promise((resolve, reject) => {
    const u = new URL(target);
    const lib = u.protocol === 'https:' ? https : http;
    const req = lib.request(
      { hostname: u.hostname, port: u.port, path: u.pathname + u.search, method: 'GET', headers },
      (res) => {
        let body = '';
        res.on('data', (d) => (body += d));
        res.on('end', () => {
          if (res.statusCode !== 200) return reject(new Error('HTTP ' + res.statusCode));
          try { resolve(JSON.parse(body)); } catch (e) { reject(e); }
        });
      }
    );
    req.on('error', reject);
    req.setTimeout(8000, () => req.destroy(new Error('timeout')));
    req.end();
  });
}

async function pollTesla() {
  if (!TESLAMATE_URL) return;
  try {
    const headers = TESLAMATE_TOKEN ? { Authorization: 'Bearer ' + TESLAMATE_TOKEN } : {};
    const j = await httpGetJson(
      TESLAMATE_URL.replace(/\/$/, '') + '/api/v1/cars/' + TESLAMATE_CAR_ID + '/status',
      headers
    );
    const s = (j.data && j.data.status) || {};
    const battery = (s.battery_details || {});
    const charging = (s.charging_details || {});
    const climate = (s.climate_details || {});
    teslaCache = {
      // cabin temperature — last reported, same as everything else here: the
      // car stops updating it the moment it goes to sleep
      insideTemp: typeof climate.inside_temp === 'number' ? climate.inside_temp : null,
      outsideTemp: typeof climate.outside_temp === 'number' ? climate.outside_temp : null,
      // usable_battery_level is what the car will actually give you; it drops
      // below battery_level in the cold, which is when you care most
      battery: battery.usable_battery_level ?? battery.battery_level ?? null,
      rangeKm: battery.rated_battery_range ?? null,
      pluggedIn: !!charging.plugged_in,
      chargingState: charging.charging_state || '',
      // "asleep"/"offline" means the reading is last-known, not current — the
      // app dims the chip rather than implying a sleeping car is reporting
      state: s.state || '',
      stateSince: s.state_since || null,
      ts: Date.now(),
    };
  } catch (_) {
    // leave the previous reading in place; the app ages it via `ts`
  }
}
if (TESLAMATE_URL) {
  setInterval(pollTesla, TESLA_POLL_MS);
  setTimeout(pollTesla, 3000);
}

/* ---- pulled sensors: poll additional local HAP bridges (settings key
   `pullSensors`) for the first temp/humidity they expose and feed the
   readings through the push-sensor pipeline — same synthetic accessory,
   staleness and history behavior as pushed ones ---- */
const PULL_SENSOR_MS = 2 * 60 * 1000;
async function pullBridgeSensors() {
  for (const src of readSettings().pullSensors) {
    const port = Number(src && src.port);
    const name = String((src && src.name) || '').trim();
    if (!port || !name) continue;
    try {
      const r = await hapRequest('GET', '/accessories', null, port);
      let temp, humidity;
      for (const acc of JSON.parse(r.body).accessories || []) {
        for (const svc of acc.services || []) {
          for (const ch of svc.characteristics || []) {
            const t = shortType(ch.type);
            if (t === '11' && typeof ch.value === 'number' && temp === undefined) temp = ch.value;
            if (t === '10' && typeof ch.value === 'number' && humidity === undefined) humidity = ch.value;
          }
        }
      }
      if (temp !== undefined || humidity !== undefined) {
        pushSensors[name] = { temp, humidity, ts: Date.now() };
        savePushSensors();
      }
    } catch (_) {
      /* bridge briefly away; next tick */
    }
  }
}
setInterval(pullBridgeSensors, PULL_SENSOR_MS);
setTimeout(pullBridgeSensors, 7000);

function hapRequest(method, pathName, body, port = HAP_PORT) {
  return new Promise((resolve, reject) => {
    const data = body ? JSON.stringify(body) : null;
    const req = http.request(
      {
        host: HAP_HOST,
        port,
        method,
        path: pathName,
        agent: false, // HAP's evented HTTP server hangs on keep-alive connections
        headers: {
          'Content-Type': 'application/json',
          Authorization: HAP_PIN,
          Connection: 'close',
          ...(data ? { 'Content-Length': Buffer.byteLength(data) } : {}),
        },
      },
      (res) => {
        let chunks = '';
        res.on('data', (c) => (chunks += c));
        res.on('end', () => resolve({ status: res.statusCode, body: chunks }));
      }
    );
    req.on('error', reject);
    if (data) req.write(data);
    req.end();
  });
}

function sanitizeSettings(s) {
  return {
    names: s.names && typeof s.names === 'object' ? s.names : {},
    groups: Array.isArray(s.groups) ? s.groups : [],
    hidden: Array.isArray(s.hidden) ? s.hidden : [],
    shellies: Array.isArray(s.shellies) ? s.shellies : [],
    // extra local HAP bridges to poll for temp/humidity, republished as
    // pushed sensors: [{ "port": 51711, "name": "Living Room" }]
    // (e.g. a Sensibo child bridge — its AC reports both, but the main
    // bridge only carries an orchestrator without humidity)
    pullSensors: Array.isArray(s.pullSensors) ? s.pullSensors : [],
    // opaque per-client panel layout: the Android app's room assignments,
    // tile order and tile sizes. The server never reads it — it holds it so
    // the layout has a copy somewhere other than one tablet's DataStore, and
    // so it can be inspected without physical access to the tablet
    layout: s.layout && typeof s.layout === 'object' ? s.layout : {},
  };
}

// cached: this was read off disk on every request, and the app polls a few
// times a second. Callers only read it, or spread it into a fresh object
let settingsCache = null;
function readSettings() {
  if (!settingsCache) {
    try {
      settingsCache = sanitizeSettings(JSON.parse(fs.readFileSync(SETTINGS_FILE, 'utf8')));
    } catch {
      settingsCache = sanitizeSettings({});
    }
  }
  return settingsCache;
}

function shellyRpc(ip, method, params) {
  return new Promise((resolve, reject) => {
    const data = params ? JSON.stringify(params) : null;
    const req = http.request(
      {
        host: ip,
        port: 80,
        method: data ? 'POST' : 'GET',
        path: '/rpc/' + method,
        timeout: 3000,
        headers: data
          ? { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(data) }
          : {},
      },
      (res) => {
        let chunks = '';
        res.on('data', (c) => (chunks += c));
        res.on('end', () => resolve({ status: res.statusCode, body: chunks }));
      }
    );
    req.on('timeout', () => req.destroy(new Error('timeout')));
    req.on('error', reject);
    if (data) req.write(data);
    req.end();
  });
}

function fetchWeather() {
  return new Promise((resolve, reject) => {
    https
      .get(WEATHER_URL, (res) => {
        let b = '';
        res.on('data', (c) => (b += c));
        res.on('end', () => resolve(b));
      })
      .on('error', reject);
  });
}

function writeSettings(s) {
  const tmp = SETTINGS_FILE + '.tmp';
  fs.writeFileSync(tmp, JSON.stringify(s, null, 2));
  fs.renameSync(tmp, SETTINGS_FILE);
  settingsCache = sanitizeSettings(s);
}

/* ---- device polling on the server's own clock ----
   Every client poll used to make a live HTTP call to each Shelly. The app
   polls every 3 s, so each device took ~1200 requests an hour, multiplied by
   however many clients were open. Worse, a device that stopped answering was
   retried at that same rate forever — the bedroom roller was hit every 3 s
   for days while it was off the network, and each attempt stalled the
   response for the full 3 s timeout.

   Now: one loop refreshes each device on a fixed cadence into a cache the
   endpoints serve, and a device that fails backs off to once a minute. */
const SHELLY_POLL_MS = 5000;
const SHELLY_BACKOFF_MAX_MS = 60000;
const shellyCache = new Map(); // ip -> { data, fails, nextTry }

function shellyEntry(ip) {
  let e = shellyCache.get(ip);
  if (!e) {
    e = { data: null, fails: 0, nextTry: 0 };
    shellyCache.set(ip, e);
  }
  return e;
}

function shellyView(ip, info) {
  return {
    ip,
    // The device's own identity, stable across DHCP leases. The app files
    // every per-tile setting under this instead of the address — the kitchen
    // unit has moved .77 -> .52 -> .51 and each move silently orphaned its
    // name, room, size and position.
    id: info.device_id,
    name: info.name,
    // type 0 = switch, type 4 = window covering (a Shelly 2.5 in roller
    // mode). Covers report a 0-100 position instead of on/off
    components: (info.components || [])
      .filter((c) => c.type === 0 || c.type === 4)
      .map((c) => ({
        id: c.id,
        type: c.type,
        name: c.name,
        state: c.state,
        apower: c.apower,
        ...(c.type === 4
          ? { pos: c.cur_pos, targetPos: c.tgt_pos, moving: c.state_str }
          : {}),
      })),
  };
}

/* ---- follow a Shelly across DHCP changes (added 2026-12-18) ----
   Shellies are configured by IP, but the router hands out new leases (the
   kitchen unit .77 -> .52 -> .51 -> .77, the bedroom shutter .62 -> .80 -> .64)
   and the tile silently vanished. Each settings entry may carry the device's
   MAC; when it stops answering we look the MAC up in the neighbour table
   (after a quick ping sweep) and rewrite the IP in settings.json. */
const SHELLY_SWEEP_NET = process.env.SHELLY_SWEEP_NET || ''; // e.g. 192.168.1.0/24
let lastSweep = 0;
function run(cmd, args, timeout) {
  return new Promise((resolve) => {
    execFile(cmd, args, { timeout }, (err, stdout) => resolve(stdout || ''));
  });
}
async function ipForMac(mac) {
  const want = String(mac).toLowerCase();
  const find = async () => {
    const out = await run('ip', ['neigh'], 3000);
    for (const line of out.split('\n')) {
      const m = line.match(/^(\d+\.\d+\.\d+\.\d+)\s.*lladdr\s+([0-9a-f:]{17})\s+(?!FAILED)/i);
      if (m && m[2].toLowerCase() === want) return m[1];
    }
    return null;
  };
  let ip = await find();
  if (!ip && SHELLY_SWEEP_NET && Date.now() - lastSweep > 120000) {
    lastSweep = Date.now();
    await run('fping', ['-a', '-g', SHELLY_SWEEP_NET, '-q', '-r1', '-t100'], 30000);
    ip = await find();
  }
  return ip;
}
const healing = new Set();
async function healShelly(dev) {
  if (!dev.mac || healing.has(dev.mac)) return;
  healing.add(dev.mac);
  try {
    const ip = await ipForMac(dev.mac);
    if (ip && ip !== dev.ip) {
      const s = JSON.parse(fs.readFileSync(SETTINGS_FILE, 'utf8'));
      const ent = (s.shellies || []).find((d) => d.mac === dev.mac);
      if (ent) {
        console.log(`shelly ${dev.mac} moved ${ent.ip} -> ${ip}, updating settings`);
        ent.ip = ip;
        writeSettings(s);
        shellyCache.delete(dev.ip);
      }
    }
  } finally {
    healing.delete(dev.mac);
  }
}

async function refreshShelly(ip) {
  const e = shellyEntry(ip);
  try {
    const r = await shellyRpc(ip, 'Shelly.GetInfoExt');
    e.data = shellyView(ip, JSON.parse(r.body));
    e.fails = 0;
    e.nextTry = Date.now() + SHELLY_POLL_MS;
  } catch (err) {
    e.fails++;
    e.data = { ip, error: String(err.message || err) };
    e.nextTry =
      Date.now() + Math.min(SHELLY_POLL_MS * 2 ** e.fails, SHELLY_BACKOFF_MAX_MS);
    if (e.fails >= 2) {
      const dev = (readSettings().shellies || []).find((d) => d.ip === ip);
      if (dev) healShelly(dev).catch(() => {});
    }
  }
}

async function pollShellies() {
  const now = Date.now();
  const list = readSettings().shellies || [];
  const configured = new Set(list.map((d) => d.ip));
  for (const ip of [...shellyCache.keys()]) {
    if (!configured.has(ip)) shellyCache.delete(ip);
  }
  await Promise.all(
    list.filter((d) => shellyEntry(d.ip).nextTry <= now).map((d) => refreshShelly(d.ip))
  );
}
setInterval(pollShellies, 1000);
setTimeout(pollShellies, 500);


/* ---- system health tile (added 2026-12-18) ----
   One place to see whether the things that quietly break are fine. No
   notifications, just a tile. Everything past Homebridge, the Shellies,
   TeslaMate and the disk is particular to one house, so each of those checks
   runs only when its env var is set, and is left out of the list otherwise. */
let healthCache = { ts: 0, body: null };
const HB_CONFIG = process.env.HB_CONFIG || '/var/lib/homebridge/config.json';
const HA_PORT = process.env.HA_PORT || '';
const ELECTRA_PROBE = process.env.ELECTRA_PROBE || '';
const SENSIBO_POD = process.env.SENSIBO_POD || '';
const BULB_LOG = process.env.BULB_LOG || '';
const BULB_IDS = (process.env.BULB_IDS || '').split(',').filter((x) => /^\w+$/.test(x));
const CIBUS_MONGO = process.env.CIBUS_MONGO || ''; // "<container>/<database>"
const PATCH_STATUS = process.env.PATCH_STATUS || '';
const BACKUP_STATUS = process.env.BACKUP_STATUS || '';
const R2_USAGE = process.env.R2_USAGE || '';
const slowCache = {}; // key -> { ts, val }
async function slow(key, ttlMs, fn) {
  const c = slowCache[key];
  if (c && Date.now() - c.ts < ttlMs) return c.val;
  let val;
  try { val = await fn(); } catch (e) { val = { status: 'warn', detail: 'check failed: ' + e.message }; }
  slowCache[key] = { ts: Date.now(), val };
  return val;
}
function withTimeout(p, ms) {
  return Promise.race([p, new Promise((_, rej) => setTimeout(() => rej(new Error('timeout')), ms))]);
}
function ago(ms) {
  const m = Math.round(ms / 60000);
  if (m < 90) return m + ' min ago';
  const h = Math.round(m / 60);
  return h < 48 ? h + ' h ago' : Math.round(h / 24) + ' d ago';
}
function readJsonFile(p) { return JSON.parse(fs.readFileSync(p, 'utf8')); }
function execOut(cmd, args, timeout) {
  return new Promise((resolve, reject) =>
    execFile(cmd, args, { timeout }, (e, out) => (e ? reject(e) : resolve(out))));
}
function sensiboPod() {
  return new Promise((resolve, reject) => {
    const cfg = readJsonFile(HB_CONFIG);
    const p = (cfg.platforms || []).find((x) => x.platform === 'SensiboAC');
    if (!p || !p.apiKey) return reject(new Error('no apiKey'));
    const req = https.get(
      { hostname: 'home.sensibo.com',
        path: '/api/v2/pods/' + SENSIBO_POD + '?fields=connectionStatus&apiKey=' + encodeURIComponent(p.apiKey),
        headers: { 'Accept-Encoding': 'gzip' }, timeout: 8000 },
      (res) => {
        const chunks = [];
        res.on('data', (c) => chunks.push(c));
        res.on('end', () => {
          try {
            let b = Buffer.concat(chunks);
            if (res.headers['content-encoding'] === 'gzip') b = zlib.gunzipSync(b);
            resolve(JSON.parse(b.toString()));
          } catch (e) { reject(e); }
        });
      });
    req.on('timeout', () => req.destroy(new Error('timeout')));
    req.on('error', reject);
  });
}
async function computeHealth() {
  const out = [];
  const add = (id, label, status, detail) => out.push({ id, label, status, detail });
  // Homebridge
  try {
    const r = await withTimeout(hapRequest('GET', '/accessories'), 5000);
    add('hb', 'Homebridge', r.status === 200 ? 'ok' : 'bad', r.status === 200 ? 'responding' : 'HTTP ' + r.status);
  } catch (e) { add('hb', 'Homebridge', 'bad', e.message); }
  // Home Assistant
  if (HA_PORT) {
    try {
      const st = await withTimeout(new Promise((res, rej) => {
        http.get({ host: '127.0.0.1', port: HA_PORT, path: '/', timeout: 4000 }, (r) => { r.resume(); res(r.statusCode); }).on('error', rej);
      }), 5000);
      add('ha', 'Home Assistant', st < 500 ? 'ok' : 'bad', 'HTTP ' + st);
    } catch (e) { add('ha', 'Home Assistant', 'bad', e.message); }
  }
  // Electra cloud (passive verdict kept by the AC failover orchestrator)
  if (ELECTRA_PROBE) {
    try {
      const p = readJsonFile(ELECTRA_PROBE);
      const age = Date.now() - p.ts;
      if (p.up) add('electra', 'Electra AC cloud', 'ok', 'connected');
      else add('electra', 'Electra AC cloud', 'warn', 'down (' + (p.how || '?') + ') — Sensibo backup is carrying the AC · checked ' + ago(age));
    } catch (e) { add('electra', 'Electra AC cloud', 'warn', 'no verdict yet'); }
  }
  // Sensibo backup blaster
  if (SENSIBO_POD) {
    const sen = await slow('sensibo', 5 * 60000, async () => {
      const j = await sensiboPod();
      const cs = (j.result && j.result.connectionStatus) || {};
      return cs.isAlive ? { status: 'ok', detail: 'online' } : { status: 'bad', detail: 'pod offline — backup IR will not work' };
    });
    add('sensibo', 'Sensibo IR backup', sen.status, sen.detail);
  }
  // Living-room bulbs (from bulb-monitor)
  if (BULB_LOG && BULB_IDS.length) {
    try {
      const lines = fs.readFileSync(BULB_LOG, 'utf8').trim().split('\n');
      const last = [...lines].reverse().find((l) => BULB_IDS.some((b) => l.includes(b + '='))) || '';
      const down = BULB_IDS.filter((b) => last.includes(b + '=') && !last.includes(b + '=up')).length;
      add('bulbs', 'Living-room bulbs', down ? 'warn' : 'ok', down ? 'a bulb is offline — ' + last.slice(20) : 'both online');
    } catch (e) { add('bulbs', 'Living-room bulbs', 'warn', 'no monitor log'); }
  }
  // Shellies
  const sh = [...shellyCache.values()].map((e) => e.data).filter(Boolean);
  const bad = sh.filter((d) => d.error);
  add('shelly', 'Shellies', bad.length ? 'bad' : 'ok', bad.length ? bad.map((d) => d.ip + ': ' + d.error).join(', ') : sh.length + ' online');
  // Cibus sync
  if (CIBUS_MONGO) {
    const cib = await slow('cibus', 5 * 60000, async () => {
      const o = await execOut('docker', ['exec', CIBUS_MONGO.split('/')[0], 'mongosh', '--quiet', CIBUS_MONGO.split('/')[1], '--eval',
        'JSON.stringify(db.settings.findOne({_id:"cibus_sync"}))'], 20000);
      const j = JSON.parse(o.trim());
      const age = Date.now() - Date.parse(j.last_success || 0);
      if (j.auth_error) return { status: 'bad', detail: 'token expired — recapture app headers' };
      if (!j.ok || age > 7 * 3600e3) return { status: 'warn', detail: 'last success ' + ago(age) + (j.error ? ' · ' + j.error : '') };
      return { status: 'ok', detail: j.cibus_active + ' vouchers · synced ' + ago(age) };
    });
    add('cibus', 'Cibus voucher sync', cib.status, cib.detail);
  }
  // TeslaMate
  if (TESLAMATE_URL) add('tesla', 'TeslaMate', teslaCache ? 'ok' : 'warn', teslaCache ? 'data flowing' : 'no data yet');
  // Saved local patches vs live files
  if (PATCH_STATUS) {
    try {
      const p = readJsonFile(PATCH_STATUS);
      const n = (p.drift || []).length + (p.missing || []).length;
      add('patches', 'Local plugin patches', n ? 'warn' : 'ok',
        n ? 'changed/overwritten: ' + [...p.drift, ...p.missing].join(', ') + ' — run local-patches/restore.sh' : p.files + ' files intact · checked ' + ago(Date.now() - Date.parse(p.checked)));
    } catch (e) { add('patches', 'Local plugin patches', 'warn', 'not checked yet'); }
  }
  // Nightly backup
  if (BACKUP_STATUS) {
    try {
      const b = readJsonFile(BACKUP_STATUS);
      const age = Date.now() - Date.parse(b.ts);
      const mb = b.bytes ? Math.round(b.bytes / 1048576) + ' MB' : '';
      if (!b.ok) add('backup', 'Nightly backup', 'bad', 'last run FAILED: ' + b.error);
      else if (age > 36 * 3600e3) add('backup', 'Nightly backup', 'bad', 'no backup for ' + ago(age));
      else if (b.upload === 'failed') add('backup', 'Nightly backup', 'warn', mb + ' · offsite upload failed');
      else {
        let r2 = '';
        try {
          const u = readJsonFile(R2_USAGE);
          const used = u.bytes / 1073741824;
          r2 = ' · R2 ' + (used < 0.01 ? Math.round(u.bytes / 1048576) + ' MB' : used.toFixed(2) + ' GB') + ' of 10 GB free';
          if (used > 5) { add('backup', 'Nightly backup', 'bad', 'R2 usage ' + used.toFixed(1) + ' GB — over the 5 GB safety limit'); throw new Error('done'); }
        } catch (e) { if (e.message === 'done') r2 = null; }
        if (r2 !== null) add('backup', 'Nightly backup', b.upload === 'ok' ? 'ok' : 'warn',
          mb + ' · ' + ago(age) + (b.upload === 'ok' ? ' · offsite OK' + r2 : ' · local only (no offsite)'));
      }
    } catch (e) { add('backup', 'Nightly backup', 'warn', 'no backup yet'); }
  }
  // Disk
  try {
    const f = fs.statfsSync('/');
    const used = 100 - Math.round((f.bavail / f.blocks) * 100);
    add('disk', 'Disk', used > 90 ? 'bad' : used > 80 ? 'warn' : 'ok', used + '% used');
  } catch (e) { /* node too old for statfs */ }
  const worst = out.some((x) => x.status === 'bad') ? 'bad' : out.some((x) => x.status === 'warn') ? 'warn' : 'ok';
  return { ts: Date.now(), status: worst, items: out };
}


/* ---- charging summary from TeslaMate's Postgres (added 2026-12-19) ----
   Only sessions inside a priced TeslaMate geofence have a cost, so kWh is
   reported separately from recorded cost. A session without a cost is not
   necessarily a free one (a Supercharger stop TeslaMate has no price for looks
   the same), so free charging is matched by place instead: FREE_CHARGING_AT is
   "lat,lon" or "lat,lon;lat,lon", each covering 300 m. What it saved is priced
   at the highest per-kWh geofence tariff, i.e. what the same energy would have
   cost at the place we normally pay. */
let chargingCache = { ts: 0, body: null };
const FREE_PLACES = (process.env.FREE_CHARGING_AT || '').split(';')
  .map((p) => p.split(',').map(Number))
  .filter((p) => p.length === 2 && p.every(Number.isFinite));
const FREE_SQL = FREE_PLACES.length
  ? '(cp.cost is null and (' + FREE_PLACES.map(([la, lo]) =>
      `111200 * sqrt(power(p.latitude::float - (${la}), 2) + power((p.longitude::float - (${lo})) * cos(radians(${la})), 2)) < 300`
    ).join(' or ') + '))'
  : 'false';
const CHARGING_SQL = `
with s as (
  select cp.start_date, cp.cost, greatest(cp.charge_energy_used, cp.charge_energy_added) as kwh,
         coalesce(${FREE_SQL}, false) as free
    from charging_processes cp left join positions p on p.id = cp.position_id
   where cp.end_date is not null)
select json_build_object(
 'months', (select coalesce(json_agg(m order by m.month), '[]') from (
    select to_char(date_trunc('month', start_date),'YYYY-MM') as month, count(*)::int as sessions,
           round(sum(kwh)::numeric,1)::float as kwh,
           round(coalesce(sum(cost),0)::numeric,2)::float as cost,
           round(coalesce(sum(kwh) filter (where cost is null),0)::numeric,1)::float as kwh_unpriced,
           round(coalesce(sum(kwh) filter (where free),0)::numeric,1)::float as kwh_free
      from s where start_date > now() - interval '6 months'
      group by 1) m),
 'free', (select row_to_json(f) from (
    select count(*)::int as sessions, round(sum(kwh)::numeric,1)::float as kwh,
           min(start_date)::date as since,
           (select max(cost_per_unit)::float from geofences where billing_type = 'per_kwh') as price
      from s where free having count(*) > 0) f),
 'last', (select row_to_json(l) from (
    select cp.start_date, cp.end_date, round(cp.charge_energy_added::numeric,1)::float as kwh_added,
           cp.cost::float as cost, g.name as place, cp.start_battery_level as from_pct, cp.end_battery_level as to_pct
      from charging_processes cp left join geofences g on g.id = cp.geofence_id
     where cp.end_date is not null order by cp.start_date desc limit 1) l)
)::text`;
async function queryCharging() {
  const out = await execOut('docker', ['exec', 'teslamate-database', 'psql', '-U', 'teslamate', '-d', 'teslamate', '-At', '-c', CHARGING_SQL], 20000);
  return JSON.parse(out.trim());
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let raw = '';
    req.on('data', (c) => {
      raw += c;
      if (raw.length > 1e6) reject(new Error('body too large'));
    });
    req.on('end', () => resolve(raw));
    req.on('error', reject);
  });
}

function json(res, status, obj) {
  res.writeHead(status, { 'Content-Type': 'application/json', 'Cache-Control': 'no-cache' });
  res.end(typeof obj === 'string' ? obj : JSON.stringify(obj));
}

const server = http.createServer(async (req, res) => {
  try {
    if (req.url === '/api/accessories' && req.method === 'GET') {
      // Homebridge serialises its whole accessory database for each of these.
      // A TTL just under the app's poll interval keeps every poll fresh while
      // collapsing bursts (and extra clients) into one upstream call. Writes
      // clear it immediately so a toggle is never answered from a stale copy.
      if (accCache.body && Date.now() - accCache.ts < ACC_TTL_MS) {
        json(res, accCache.status, accCache.body);
        return;
      }
      const r = await hapRequest('GET', '/accessories');
      let body = r.body;
      // splice pushed sensors in as regular accessories
      try {
        const j = JSON.parse(body);
        j.accessories = (j.accessories || []).concat(syntheticAccessories());
        body = JSON.stringify(j);
      } catch (_) {
        /* HAP hiccup — pass its response through untouched */
      }
      if (r.status === 200) accCache = { ts: Date.now(), status: r.status, body };
      json(res, r.status, body);
      return;
    }

    if (req.url.startsWith('/api/push-sensor') && (req.method === 'POST' || req.method === 'GET')) {
      let name, temp, humidity;
      if (req.method === 'POST') {
        const b = JSON.parse((await readBody(req)) || '{}');
        name = b.name; temp = b.temp; humidity = b.humidity;
      } else {
        const q = new URL(req.url, 'http://x').searchParams;
        name = q.get('name'); temp = q.get('temp'); humidity = q.get('humidity');
      }
      name = String(name || '').trim();
      const num = (v) => (v === null || v === undefined || v === '' ? undefined : Number(v));
      temp = num(temp);
      humidity = num(humidity);
      const bad = (v) => v !== undefined && !Number.isFinite(v);
      if (!name || name.length > 40 || bad(temp) || bad(humidity) ||
          (temp === undefined && humidity === undefined)) {
        json(res, 400, { error: 'name and a numeric temp and/or humidity required' });
        return;
      }
      pushSensors[name] = { temp, humidity, ts: Date.now() };
      savePushSensors();
      json(res, 200, { ok: true });
      return;
    }

    if (req.url === '/api/set' && req.method === 'POST') {
      const raw = await readBody(req);
      const body = JSON.parse(raw);
      // accept either {aid,iid,value} or {characteristics:[{aid,iid,value},...]}
      const chars = Array.isArray(body.characteristics)
        ? body.characteristics
        : [{ aid: body.aid, iid: body.iid, value: body.value }];
      if (!chars.every((c) => typeof c.aid === 'number' && typeof c.iid === 'number')) {
        json(res, 400, { error: 'aid and iid must be numbers' });
        return;
      }
      const r = await hapRequest('PUT', '/characteristics', { characteristics: chars });
      accCache.ts = 0; // next read must see the new state
      json(res, r.status === 204 ? 200 : r.status, r.body || '{"ok":true}');
      return;
    }

    if (req.url === '/api/health' && req.method === 'GET') {
      if (!healthCache.body || Date.now() - healthCache.ts > 20000) {
        healthCache = { ts: Date.now(), body: await computeHealth() };
      }
      json(res, 200, healthCache.body);
      return;
    }

    if (req.url === '/api/charging' && req.method === 'GET') {
      if (!chargingCache.body || Date.now() - chargingCache.ts > 5 * 60000) {
        try { chargingCache = { ts: Date.now(), body: await queryCharging() }; }
        catch (e) { if (!chargingCache.body) { json(res, 502, { error: String(e.message) }); return; } }
      }
      json(res, 200, chargingCache.body);
      return;
    }

    if (req.url === '/api/weather' && req.method === 'GET') {
      if (!weatherCache.body || Date.now() - weatherCache.ts > 10 * 60 * 1000) {
        try {
          weatherCache = { ts: Date.now(), body: await fetchWeather() };
        } catch (e) {
          if (!weatherCache.body) {
            json(res, 502, { error: 'weather fetch failed: ' + e.message });
            return;
          }
          // keep serving the stale cache if the API is briefly unreachable
        }
      }
      json(res, 200, weatherCache.body);
      return;
    }

    // `?hours=N` trims the response to the recent window. The tile sparklines
    // only draw 24 h but used to pull the whole 7-day ring every 5 minutes and
    // throw ~86 % of it away; the history sheet still asks for everything.
    // 204 when the feature isn't configured, so the app can simply not draw
    // the chip rather than having to special-case an error body
    if (req.url === '/api/tesla' && req.method === 'GET') {
      if (!teslaCache) {
        res.writeHead(204).end();
        return;
      }
      json(res, 200, teslaCache);
      return;
    }

    if (req.url.split('?')[0] === '/api/history' && req.method === 'GET') {
      const hours = Number(new URL(req.url, 'http://x').searchParams.get('hours'));
      if (!Number.isFinite(hours) || hours <= 0) {
        json(res, 200, history);
        return;
      }
      const from = Date.now() - hours * 3600 * 1000;
      const trimmed = {};
      for (const [k, pts] of Object.entries(history)) {
        const recent = pts.filter((p) => p[0] >= from);
        if (recent.length) trimmed[k] = recent;
      }
      json(res, 200, trimmed);
      return;
    }

    // Scrypted (or anything on the LAN) hits /ring when the doorbell is
    // pressed; the app polls /api/doorbell and pops its live view
    if (req.url === '/api/doorbell' && req.method === 'GET') {
      json(res, 200, { ring: doorbellRing });
      return;
    }
    if (req.url === '/api/doorbell/ring' && (req.method === 'POST' || req.method === 'GET')) {
      doorbellRing = Date.now();
      json(res, 200, { ok: true, ring: doorbellRing });
      return;
    }

    if (req.url.startsWith('/api/snapshot') && req.method === 'GET') {
      const params = new URL(req.url, 'http://x').searchParams;
      const rtsp = loopbackRtsp(params.get('url') || '');
      if (!rtsp) {
        json(res, 400, { error: 'valid rtsp url required' });
        return;
      }
      const sendJpeg = (buf, ts) => {
        res.writeHead(200, {
          'Content-Type': 'image/jpeg',
          'Cache-Control': 'no-cache',
          'X-Snapshot-Ts': String(ts),
        });
        res.end(buf);
      };
      // cached=only never touches the camera — the dashboard tile uses it to
      // show the last frame from a ring/peek without waking a battery cam
      if (params.get('cached') === 'only') {
        if (snapCache.url === rtsp && snapCache.buf) sendJpeg(snapCache.buf, snapCache.ts);
        else json(res, 404, { error: 'no cached snapshot yet' });
        return;
      }
      if (snapCache.url === rtsp && Date.now() - snapCache.ts < SNAP_TTL_MS && snapCache.buf) {
        sendJpeg(snapCache.buf, snapCache.ts);
        return;
      }
      try {
        const buf = await grabSnapshot(rtsp);
        snapCache = { url: rtsp, ts: Date.now(), buf };
        sendJpeg(buf, snapCache.ts);
      } catch (e) {
        json(res, 502, { error: 'snapshot failed: ' + String(e.message || e) });
      }
      return;
    }

    if (req.url === '/api/shelly' && req.method === 'GET') {
      const out = (readSettings().shellies || []).map((dev) => {
        const e = shellyCache.get(dev.ip);
        return (e && e.data) || { ip: dev.ip, error: 'not polled yet' };
      });
      json(res, 200, out);
      return;
    }

    if (req.url === '/api/shelly/set' && req.method === 'POST') {
      const raw = await readBody(req);
      const { ip, id, type, state, pos } = JSON.parse(raw);
      const allowed = readSettings().shellies.some((d) => d.ip === ip);
      if (!allowed) {
        json(res, 403, { error: 'unknown shelly ip' });
        return;
      }
      // a cover takes a target position; a switch takes on/off. Verified
      // against the Shelly 2.5 running the HomeKit firmware, which is the only
      // API these units expose (no Gen2 Cover.* RPC — that 404s)
      const isCover = Number(type) === 4;
      const r = await shellyRpc(ip, 'Shelly.SetState', {
        id: Number(id),
        type: Number(type) || 0,
        state: isCover
          ? { tgt_pos: Math.max(0, Math.min(100, Math.round(Number(pos)))) }
          : { state: !!state },
      });
      shellyEntry(ip).nextTry = 0; // re-read this device on the next tick
      json(res, r.status === 200 ? 200 : r.status, '{"ok":true}');
      return;
    }

    if (req.url === '/api/settings' && req.method === 'GET') {
      json(res, 200, readSettings());
      return;
    }

    if (req.url === '/api/settings' && req.method === 'POST') {
      const raw = await readBody(req);
      const s = JSON.parse(raw);
      if (!s || typeof s !== 'object') {
        json(res, 400, { error: 'settings must be an object' });
        return;
      }
      // merge over the stored settings rather than replacing them: clients
      // only send the keys they know about, and an older one (the Android app
      // has no notion of pullSensors) must not silently wipe a key just by
      // saving a tile rename. A key the client DID send still wins, including
      // an empty array — that's a deliberate "clear this list"
      const clean = sanitizeSettings({ ...readSettings(), ...s });
      writeSettings(clean);
      json(res, 200, clean);
      return;
    }

    // PWA static assets (manifest, service worker, icons)
    const STATIC = {
      '/manifest.webmanifest': ['application/manifest+json', 'manifest.webmanifest'],
      '/sw.js': ['text/javascript; charset=utf-8', 'sw.js'],
      '/icon-192.png': ['image/png', 'icon-192.png'],
      '/icon-512.png': ['image/png', 'icon-512.png'],
      '/icon-maskable.png': ['image/png', 'icon-maskable.png'],
    };
    if (req.method === 'GET' && STATIC[req.url]) {
      const [type, file] = STATIC[req.url];
      const buf = fs.readFileSync(path.join(__dirname, 'public', file));
      res.writeHead(200, {
        'Content-Type': type,
        'Cache-Control': req.url === '/sw.js' ? 'no-cache' : 'public, max-age=86400',
      });
      res.end(buf);
      return;
    }

    if (req.url === '/' || req.url === '/index.html') {
      const html = fs.readFileSync(path.join(__dirname, 'public', 'index.html'));
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-cache' });
      res.end(html);
      return;
    }

    res.writeHead(404);
    res.end('not found');
  } catch (e) {
    json(res, 500, { error: String(e) });
  }
});

server.listen(LISTEN_PORT, '0.0.0.0', () => {
  console.log(`hb-dashboard listening on http://0.0.0.0:${LISTEN_PORT}`);
});
