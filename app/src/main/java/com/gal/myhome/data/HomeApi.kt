package com.gal.myhome.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class HomeApi {

    // overwritten from Prefs before any real request; this initial value is
    // never actually hit
    @Volatile
    var baseUrl: String = "http://192.168.1.100:8090"

    private val json = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
    // a cold snapshot waits on ffmpeg's DTLS handshake + first keyframe (~6s),
    // so it gets its own longer-read client
    private val snapshotClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private fun url(path: String) = baseUrl.trimEnd('/') + path

    private fun getBody(path: String): String {
        client.newCall(Request.Builder().url(url(path)).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for $path")
            return resp.body?.string() ?: throw IOException("empty body for $path")
        }
    }

    private fun postBody(path: String, body: String) {
        client.newCall(
            Request.Builder().url(url(path)).post(body.toRequestBody(json)).build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for $path")
        }
    }

    suspend fun accessories(): List<Acc> = withContext(Dispatchers.IO) {
        val root = JSONObject(getBody("/api/accessories"))
        val arr = root.getJSONArray("accessories")
        (0 until arr.length()).map { parseAcc(arr.getJSONObject(it)) }
    }

    suspend fun shelly(): List<ShellyDevice> = withContext(Dispatchers.IO) {
        val arr = JSONArray(getBody("/api/shelly"))
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            if (o.has("error") || !o.has("components")) return@mapNotNull null
            val comps = o.getJSONArray("components")
            ShellyDevice(
                ip = o.getString("ip"),
                id = o.optString("id", "").ifEmpty { null },
                name = o.optString("name", "").ifEmpty { null },
                comps = (0 until comps.length()).map { j ->
                    val c = comps.getJSONObject(j)
                    ShellyComp(
                        id = c.getInt("id"),
                        type = c.optString("type", "switch"),
                        name = c.optString("name", "").ifEmpty { null },
                        state = c.optBoolean("state", false),
                        apower = c.optDouble("apower", 0.0),
                        pos = if (c.has("pos")) c.optInt("pos", 0) else null,
                    )
                },
            )
        }
    }

    suspend fun weather(): Weather = withContext(Dispatchers.IO) {
        val o = JSONObject(getBody("/api/weather"))
        val cur = o.getJSONObject("current")
        val daily = o.getJSONObject("daily")

        // hourly forecast: everything after the current hour ("time" entries
        // are local ISO like 2026-07-05T14:00 — string compare works). Absent
        // until the server is updated to request hourly data; optJSONObject
        // keeps old-server responses parsing fine.
        val hours = mutableListOf<HourForecast>()
        o.optJSONObject("hourly")?.let { hourly ->
            val times = hourly.getJSONArray("time")
            val temps = hourly.getJSONArray("temperature_2m")
            val codes = hourly.getJSONArray("weather_code")
            val rains = hourly.optJSONArray("precipitation_probability")
            val nowIso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:00", java.util.Locale.US)
                .format(java.util.Date())
            for (i in 0 until times.length()) {
                val t = times.getString(i)
                if (t <= nowIso || hours.size >= 6) continue
                hours.add(HourForecast(
                    hour = t.substring(11, 13).toInt(),
                    temp = temps.getDouble(i),
                    code = codes.getInt(i),
                    rain = rains?.optInt(i) ?: 0,
                ))
            }
        }

        Weather(
            temp = cur.getDouble("temperature_2m"),
            feels = cur.getDouble("apparent_temperature"),
            code = cur.getInt("weather_code"),
            humidity = cur.getInt("relative_humidity_2m"),
            wind = cur.getDouble("wind_speed_10m"),
            hi = daily.getJSONArray("temperature_2m_max").getDouble(0),
            lo = daily.getJSONArray("temperature_2m_min").getDouble(0),
            rainToday = daily.optJSONArray("precipitation_probability_max")?.optInt(0),
            hours = hours,
        )
    }

    class Snapshot(val bytes: ByteArray, val ts: Long)

    /** One JPEG frame grabbed server-side from a camera's RTSP stream. */
    suspend fun snapshot(rtspUrl: String): ByteArray = withContext(Dispatchers.IO) {
        val enc = java.net.URLEncoder.encode(rtspUrl, "UTF-8")
        snapshotClient.newCall(Request.Builder().url(url("/api/snapshot?url=$enc")).build())
            .execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for snapshot")
                resp.body?.bytes() ?: throw IOException("empty snapshot")
            }
    }

    /** The server's last cached frame, without waking the camera; null if the
     * server hasn't grabbed one since it started. */
    suspend fun snapshotCached(rtspUrl: String): Snapshot? = withContext(Dispatchers.IO) {
        val enc = java.net.URLEncoder.encode(rtspUrl, "UTF-8")
        client.newCall(Request.Builder().url(url("/api/snapshot?cached=only&url=$enc")).build())
            .execute().use { resp ->
                if (resp.code == 404) return@use null
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} for cached snapshot")
                val bytes = resp.body?.bytes() ?: return@use null
                Snapshot(bytes, resp.header("X-Snapshot-Ts")?.toLongOrNull() ?: 0L)
            }
    }

    /** Epoch ms of the last doorbell press (0 = never); set by Scrypted
     * calling the server's /api/doorbell/ring webhook. */
    suspend fun doorbellRing(): Long = withContext(Dispatchers.IO) {
        JSONObject(getBody("/api/doorbell")).optLong("ring", 0L)
    }

    /** Model 3 charge via the server's TeslaMate relay; null when the server
     * has no TeslaMate configured (204) or is too old to know the route. */
    suspend fun tesla(): Tesla? = withContext(Dispatchers.IO) {
        val body = try { getBody("/api/tesla") } catch (_: Exception) { return@withContext null }
        if (body.isBlank()) return@withContext null
        val o = JSONObject(body)
        val battery = o.optInt("battery", -1)
        if (battery < 0) return@withContext null
        Tesla(
            battery = battery,
            rangeKm = o.optDouble("rangeKm").takeIf { !it.isNaN() },
            insideTemp = o.optDouble("insideTemp").takeIf { !it.isNaN() },
            pluggedIn = o.optBoolean("pluggedIn", false),
            chargingState = o.optString("chargingState", ""),
            state = o.optString("state", ""),
            ts = o.optLong("ts", 0L),
            stateSince = o.optString("stateSince", "").takeIf { it.isNotBlank() }?.let {
                try {
                    java.time.OffsetDateTime.parse(it).toInstant().toEpochMilli()
                } catch (_: Exception) { null }
            },
        )
    }

    /** Null when the server doesn't serve the route, so the chip stays hidden. */
    suspend fun health(): Health? = withContext(Dispatchers.IO) {
        val body = try { getBody("/api/health") } catch (_: Exception) { return@withContext null }
        val arr = JSONObject(body).optJSONArray("items") ?: return@withContext null
        Health((0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            HealthItem(o.optString("label"), o.optString("status"), o.optString("detail"))
        })
    }

    suspend fun charging(): Charging? = withContext(Dispatchers.IO) {
        val body = try { getBody("/api/charging") } catch (_: Exception) { return@withContext null }
        val o = JSONObject(body)
        val arr = o.optJSONArray("months") ?: return@withContext null
        Charging(
            months = (0 until arr.length()).map { i ->
                val m = arr.getJSONObject(i)
                ChargeMonth(
                    month = m.optString("month"),
                    sessions = m.optInt("sessions"),
                    kwh = m.optDouble("kwh", 0.0),
                    cost = m.optDouble("cost", 0.0),
                    kwhFree = m.optDouble("kwh_free", 0.0),
                )
            },
            last = o.optJSONObject("last")?.let { l ->
                LastCharge(
                    startDate = l.optString("start_date"),
                    kwh = l.optDouble("kwh_added", 0.0),
                    fromPct = l.optInt("from_pct", -1).takeIf { it >= 0 },
                    toPct = l.optInt("to_pct", -1).takeIf { it >= 0 },
                )
            },
            // absent unless the server knows a free place and a tariff to
            // price it at; without both there is no saving to state
            free = o.optJSONObject("free")?.let { f ->
                val price = f.optDouble("price", 0.0)
                if (price > 0) FreeCharging(
                    sessions = f.optInt("sessions"),
                    kwh = f.optDouble("kwh", 0.0),
                    since = f.optString("since"),
                    price = price,
                ) else null
            },
        )
    }

    // "<accessory name>|<temp|humidity|pm25>" -> [(epoch ms, value)]
    // hours > 0 trims to a recent window server-side; the tile sparklines only
    // need 24 h and used to download the whole 7-day ring every 5 minutes
    suspend fun history(hours: Int = 0): Map<String, List<Pair<Long, Double>>> = withContext(Dispatchers.IO) {
        val path = if (hours > 0) "/api/history?hours=$hours" else "/api/history"
        val o = JSONObject(getBody(path))
        buildMap {
            o.keys().forEach { k ->
                val arr = o.getJSONArray(k)
                put(k, (0 until arr.length()).map { i ->
                    val p = arr.getJSONArray(i)
                    p.getLong(0) to p.getDouble(1)
                })
            }
        }
    }

    suspend fun settings(): ServerSettings = withContext(Dispatchers.IO) {
        val o = JSONObject(getBody("/api/settings"))
        val s = ServerSettings()
        o.optJSONObject("names")?.let { n ->
            n.keys().forEach { k -> s.names[k] = n.getString(k) }
        }
        o.optJSONArray("groups")?.let { g ->
            for (i in 0 until g.length()) {
                val go = g.getJSONObject(i)
                val members = go.optJSONArray("members") ?: JSONArray()
                s.groups.add(Group(
                    name = go.optString("name", "Group"),
                    members = (0 until members.length()).map { members.getString(it) },
                ))
            }
        }
        o.optJSONArray("hidden")?.let { h ->
            for (i in 0 until h.length()) s.hidden.add(h.getString(i))
        }
        o.optJSONArray("shellies")?.let { sh -> s.shelliesRaw = sh.toString() }
        o.optJSONArray("pullSensors")?.let { ps -> s.pullSensorsRaw = ps.toString() }
        o.optJSONObject("layout")?.let { l -> s.layoutRaw = l.toString() }
        s
    }

    suspend fun saveSettings(s: ServerSettings) = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("names", JSONObject(s.names as Map<*, *>))
        o.put("groups", JSONArray(s.groups.map { g ->
            JSONObject().put("name", g.name).put("members", JSONArray(g.members))
        }))
        o.put("hidden", JSONArray(s.hidden))
        o.put("shellies", JSONArray(s.shelliesRaw))
        o.put("pullSensors", JSONArray(s.pullSensorsRaw))
        o.put("layout", JSONObject(s.layoutRaw))
        postBody("/api/settings", o.toString())
    }

    suspend fun setChars(targets: List<Target>, value: Any) = withContext(Dispatchers.IO) {
        val chars = JSONArray(targets.map { t ->
            JSONObject().put("aid", t.aid).put("iid", t.iid).put("value", value)
        })
        postBody("/api/set", JSONObject().put("characteristics", chars).toString())
    }

    /** Window covering: 0 = closed, 100 = fully open. */
    suspend fun setShellyPos(ip: String, id: Int, pos: Int) = withContext(Dispatchers.IO) {
        postBody(
            "/api/shelly/set",
            JSONObject().put("ip", ip).put("id", id).put("type", 4)
                .put("pos", pos.coerceIn(0, 100)).toString(),
        )
    }

    suspend fun setShelly(ip: String, id: Int, type: String, state: Boolean) =
        withContext(Dispatchers.IO) {
            postBody("/api/shelly/set", JSONObject()
                .put("ip", ip).put("id", id).put("type", type).put("state", state)
                .toString())
        }

    private fun parseAcc(o: JSONObject): Acc {
        val services = o.getJSONArray("services")
        return Acc(
            aid = o.getInt("aid"),
            services = (0 until services.length()).map { i ->
                val s = services.getJSONObject(i)
                val chars = s.getJSONArray("characteristics")
                Svc(
                    type = s.getString("type"),
                    chars = (0 until chars.length()).map { j -> parseChr(chars.getJSONObject(j)) },
                )
            },
        )
    }

    private fun parseChr(c: JSONObject): Chr {
        val valid = c.optJSONArray("valid-values")?.let { v ->
            (0 until v.length()).map { v.getInt(it) }
        }
        return Chr(
            iid = c.getInt("iid"),
            type = c.getString("type"),
            value = if (c.isNull("value")) null else c.get("value"),
            minValue = if (c.has("minValue")) c.optDouble("minValue") else null,
            maxValue = if (c.has("maxValue")) c.optDouble("maxValue") else null,
            minStep = if (c.has("minStep")) c.optDouble("minStep") else null,
            validValues = valid,
        )
    }
}
