#!/usr/bin/env python3
"""
Push Tuya temperature/humidity sensors into hb-dashboard.

Why a separate script: server.js has no npm dependencies and is not going to
grow a Tuya protocol implementation for this. tinytuya already lives on the Pi
for the blind, so this reuses that venv and feeds the readings through the
dashboard's existing /api/push-sensor endpoint — which means the tile, the
comfort band and the 24 h graph all come free, exactly like the Living Room
sensor pulled from the Sensibo bridge.

Local polling, not the Tuya cloud: these sensors broadcast on the LAN, so
readings are as fresh as the poll interval rather than whatever the cloud last
heard. A sensor that stays asleep will simply not answer, and its tile ages
out on the dashboard's own staleness rules.

Cloud fallback (2026-12-24): this sensor's local port sometimes wedges for hours
or days (accepts TCP, then closes at once) while its cloud link keeps working.
When the local read fails, the reading is fetched from the Tuya cloud with the
credentials in tinytuya.json, at most every CLOUD_SECONDS to spare the API quota.
Local is still tried first every cycle, so it switches back by itself.

Local keys are read from the tinytuya wizard's devices.json — run

    /var/lib/homebridge/tuya-blind/venv/bin/python -m tinytuya wizard

in the same directory as this script, and every paired device's key lands
there. Nothing here needs the key pasted anywhere by hand.

Run with:
    /var/lib/homebridge/tuya-blind/venv/bin/python tuya-sensor-push.py
"""
import json
import os
import sys
import time
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
DEVICES_JSON = os.path.join(HERE, "devices.json")
DASHBOARD = os.environ.get("DASHBOARD_URL", "http://127.0.0.1:8090")
INTERVAL = int(os.environ.get("TUYA_POLL_SECONDS", "120"))
CLOUD_JSON = os.path.join(HERE, "tinytuya.json")
CLOUD_SECONDS = int(os.environ.get("TUYA_CLOUD_SECONDS", "600"))
CLOUD_MAX_AGE = 3 * 3600  # ignore cloud values the sensor reported longer ago

# device id -> the name its dashboard tile should carry. "Bedroom" matches the
# app's built-in defaults (Room.BEDROOM, medium tile), so it needs no setup.
SENSORS = {
    "bfe36d02b20011353dicr1": "Bedroom",
}

try:
    import tinytuya
except ImportError:
    sys.exit("tinytuya missing — run this with the tuya-blind venv's python")


def load_keys():
    """id -> (key, ip, version) from the tinytuya wizard's output."""
    out = {}
    try:
        with open(DEVICES_JSON) as f:
            for d in json.load(f):
                if d.get("id") and d.get("key"):
                    out[d["id"]] = (d["key"], d.get("ip"), d.get("version") or d.get("ver") or 3.3)
    except FileNotFoundError:
        pass
    except Exception as e:
        print("devices.json unreadable: %s" % e, flush=True)
    return out


def find_ip(dev_id, fallback):
    """Prefer a live broadcast over whatever the wizard last recorded — these
    devices move around on DHCP like everything else in this house."""
    try:
        found = tinytuya.deviceScan(False, 12)
        for ip, d in found.items():
            if d.get("gwId") == dev_id:
                return ip
    except Exception:
        pass
    return fallback


def read(dev_id, key, ip, ver):
    d = tinytuya.Device(dev_id, ip, key, version=float(ver))
    d.set_socketTimeout(6)
    d.set_socketRetryLimit(1)  # don't hammer a wedged sensor
    for _ in range(2):
        s = d.status()
        if isinstance(s, dict) and "dps" in s:
            return s["dps"]
        time.sleep(1)
    return None


def to_reading(dps):
    """Tuya temp sensors vary in which dp carries what, and most report
    temperature scaled by 10. Rather than hardcode one product's mapping,
    recognise the shape: a plausible temperature and a plausible humidity."""
    temp = hum = None
    for k in ("1", "101", "va_temperature", "temp_current"):
        if k in dps and isinstance(dps[k], (int, float)):
            v = float(dps[k])
            temp = v / 10.0 if abs(v) > 80 else v
            break
    for k in ("2", "102", "va_humidity", "humidity_value"):
        if k in dps and isinstance(dps[k], (int, float)):
            v = float(dps[k])
            hum = v / 10.0 if v > 100 else v
            break
    return temp, hum


_last_cloud = {}


def read_cloud(dev_id):
    """(temp, hum) from the Tuya cloud, or None if not due or too old."""
    now = time.time()
    if now - _last_cloud.get(dev_id, 0) < CLOUD_SECONDS:
        return None
    _last_cloud[dev_id] = now
    with open(CLOUD_JSON) as f:
        c = json.load(f)
    cloud = tinytuya.Cloud(apiRegion=c["apiRegion"], apiKey=c["apiKey"],
                           apiSecret=c["apiSecret"], apiDeviceID=dev_id)
    if cloud.error:
        raise RuntimeError("cloud login: %s" % cloud.error)
    r = cloud.cloudrequest("/v2.0/cloud/thing/%s/shadow/properties" % dev_id) or {}
    if not r.get("success"):
        raise RuntimeError("cloud: %s %s" % (r.get("code"), r.get("msg") or r))
    vals = {p["code"]: p["value"] for p in r["result"]["properties"]
            if now - p["time"] / 1000 < CLOUD_MAX_AGE}
    # these codes are documented by the cloud, so scale exactly: temp is x10
    temp = vals.get("temp_current", vals.get("va_temperature"))
    hum = vals.get("humidity_value", vals.get("va_humidity"))
    if temp is None and hum is None:
        raise RuntimeError("cloud: no recent reading")
    return (temp / 10.0 if temp is not None else None), hum


def push_from_cloud(dev_id, name):
    try:
        got = read_cloud(dev_id)
        if got:
            push(name, *got, source="cloud")
    except Exception as e:
        print("%s: %s" % (name, e), flush=True)


def push(name, temp, hum, source="local"):
    body = {"name": name}
    if temp is not None:
        body["temp"] = round(temp, 1)
    if hum is not None:
        body["humidity"] = round(hum)
    if len(body) == 1:
        return
    req = urllib.request.Request(
        DASHBOARD.rstrip("/") + "/api/push-sensor",
        data=json.dumps(body).encode(),
        headers={"Content-Type": "application/json"},
    )
    urllib.request.urlopen(req, timeout=8).read()
    print("pushed %s (%s)" % (body, source), flush=True)


def main():
    while True:
        keys = load_keys()
        if not keys:
            print(
                "no local keys yet — run `python -m tinytuya wizard` in %s" % HERE,
                flush=True,
            )
        for dev_id, name in SENSORS.items():
            if dev_id not in keys:
                continue
            key, ip, ver = keys[dev_id]
            ip = find_ip(dev_id, ip)
            if not ip:
                print("%s: not on the network right now" % name, flush=True)
                push_from_cloud(dev_id, name)
                continue
            try:
                dps = read(dev_id, key, ip, ver)
            except Exception as e:
                print("%s: %s" % (name, e), flush=True)
                dps = None
            if not dps:
                print("%s: no reply from %s" % (name, ip), flush=True)
                push_from_cloud(dev_id, name)
                continue
            temp, hum = to_reading(dps)
            if temp is None and hum is None:
                # first run against an unknown product: show what it sent so the
                # mapping above can be corrected rather than guessed at again
                print("%s: unrecognised dps %s" % (name, dps), flush=True)
                continue
            try:
                push(name, temp, hum)
            except Exception as e:
                print("%s: push failed: %s" % (name, e), flush=True)
        time.sleep(INTERVAL)


if __name__ == "__main__":
    main()
