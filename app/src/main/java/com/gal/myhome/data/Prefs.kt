package com.gal.myhome.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ClockFormat { SYSTEM, H12, H24 }
enum class Accent { AMBER, BLUE, GREEN, PURPLE }
enum class SortMode { AUTO, NAME }
enum class Density { COMPACT, DEFAULT, LARGE }

enum class Room(val label: String, val priority: Int) {
    LIVING("Living Room", 0),
    WHOLE_HOME("Whole home", 1),
    BEDROOM("Bedroom", 2),
    BABY("Arbel's Room", 3),
    OTHER("Other", 4),
}

enum class TileWidth(val units: Int, val label: String) {
    SMALL(1, "S"), MEDIUM(2, "M"), LARGE(3, "L"),
}
enum class TileHeight { NORMAL, HALF }
data class TileSizeCfg(val width: TileWidth = TileWidth.MEDIUM, val height: TileHeight = TileHeight.NORMAL)

// Sensible assignments for the devices this home has today; overridable in
// Settings. Shelly keys used to carry the device's IP, so every DHCP move
// orphaned the name, room, size and order of its tiles — the kitchen unit
// went .77 -> .52 -> .51 and the bedroom roller .56 -> .80 (new hardware),
// each time silently. Keys are now the firmware's own device id, which
// survives both a new lease and a replacement unit of the same model.
private val DEFAULT_ROOMS = mapOf(
    "g:color-a01f7d|color-a575ef" to Room.LIVING,
    "s:shellyswitch25-7BED24:1" to Room.LIVING,
    "s:shellyswitch25-7BED24:2" to Room.LIVING,
    "a:Curtain" to Room.LIVING,
    // Shelly 2.5 in roller mode, bedroom window
    "s:ShellyPlus2PM-08F9E0FCEF3C:1" to Room.BEDROOM,
    "a:Mi Air Purifier" to Room.LIVING,
    "a:AC" to Room.LIVING,
    "a:מזגן AC" to Room.WHOLE_HOME,
    "a:Ceeling light" to Room.BEDROOM, // pre-rename spelling, kept for old installs
    "a:Ceiling Light" to Room.BEDROOM,
    "a:ceilb-4dc114" to Room.BABY,
    "a:Temperature and Humidity sensor" to Room.BABY,
    // synthetic sensor pushed to the server by the bedroom HomePod's automation
    "a:Bedroom" to Room.BEDROOM,
    // synthetic sensor pulled from the Sensibo child bridge by the server
    "a:Living Room" to Room.LIVING,
)

// same idea as DEFAULT_ROOMS: sensible starting sizes, overridable per tile in
// Settings. Kitchen/Dining pair into one stacked column (same width, Half
// height), as do the Curtain and the bedroom shutter, so both actually render
// short instead of silently reverting to Normal height (a lone unpaired
// Half-height tile has no matching neighbor to share a column with, so it
// would otherwise render at full height with a dead half-cell under it). They
// fit without scrolling because DashboardScreen sizes their (few, simple)
// controls with equal-share weights rather than a fixed/intrinsic height.
// The sensor sizes below only apply in portrait: in landscape the climate
// readings render in their own strip under the header, at a uniform size.
private val DEFAULT_SIZES = mapOf(
    "a:מזגן AC" to TileSizeCfg(TileWidth.LARGE, TileHeight.NORMAL),
    // full height, one unit each: at half height these two were slivers too
    // small to hit reliably, and they're the most-tapped tiles on the panel
    "s:shellyswitch25-7BED24:1" to TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL),
    "s:shellyswitch25-7BED24:2" to TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL),
    // the bedroom unit is a roller shutter and its travel is the vertical
    // axis, so it wants the opposite shape to the curtain: one unit wide and
    // full height. The curtain travels sideways and gets the wide window
    "a:Curtain" to TileSizeCfg(TileWidth.MEDIUM, TileHeight.NORMAL),
    "s:ShellyPlus2PM-08F9E0FCEF3C:1" to TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL),
    // lights carry a name, a warmth row and a brightness bar; full height so
    // they share a row with the full-height tiles beside them instead of
    // leaving a half-height hole under themselves
    "g:color-a01f7d|color-a575ef" to TileSizeCfg(TileWidth.MEDIUM, TileHeight.NORMAL),
    "a:ceilb-4dc114" to TileSizeCfg(TileWidth.MEDIUM, TileHeight.NORMAL),
    // Auto/Turbo is two segments — it stays usable at one unit wide. Full
    // height because it has no half-tile partner left: the air-quality tile
    // that used to sit under it moved to the climate strip, and a lone Half
    // tile just leaves the bottom of its column empty
    "a:Mi Air Purifier" to TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL),
    // sensor tiles are pure readouts — compact by default…
    "a:Mi Air Purifier:aq" to TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL),
    // …except the room-climate pair: Large + Half so the nursery and living
    // room readings stack into one column, hero-wide but half-tall each
    "a:Temperature and Humidity sensor" to TileSizeCfg(TileWidth.LARGE, TileHeight.HALF),
    "a:Bedroom" to TileSizeCfg(TileWidth.MEDIUM, TileHeight.NORMAL),
    "a:Living Room" to TileSizeCfg(TileWidth.LARGE, TileHeight.HALF),
)

// Tiles that should render as one stacked column, whatever room each belongs
// to. The automatic sort orders by room then kind, so two tiles can never end
// up adjacent unless they share a room AND a sort weight — the two window
// coverings sit in different rooms and are separated by the sensor tiles, so
// no amount of sizing makes packRow pair them. The second key is pulled up
// next to the first and adopts its row.
// (Empty today. The curtain/roller entry was removed once the panel's own
// order put them next to each other: pairUp also hands the moved tile the
// FIRST tile's room, which silently merged the bedroom roller into the living
// room's row and made it impossible to start a new row at the roller.)
internal val DEFAULT_PAIRS = listOf<Pair<String, String>>()

// Window coverings that travel VERTICALLY — a roller shutter comes down from
// the top, where the living-room curtain draws sideways. Nothing in the
// protocol says which a device is (the same Shelly roller firmware drives
// both, and HomeKit's WindowCovering has no orientation), so it's a per-device
// fact like the room assignments above.
internal val DEFAULT_VERTICAL_COVERS = setOf("s:ShellyPlus2PM-08F9E0FCEF3C:1")

// fine-grained per-tile width trim (±15 % etc.) that the coarse S/M/L unit
// system can't express; applied as a multiplier on the tile's unit width.
// Doorbell cameras get their own +15 % via the doorbell flag in the VM.
// (The nursery sensor's old -15 % went away when the climate tiles started
// stacking into a shared column.)
internal val DEFAULT_WIDTH_FACTORS = mapOf(
    // the AC carries a mode dropdown, a three-way fan row and a setpoint
    // stepper side by side; at exactly two units the segments crowd
    "a:AC" to 1.15f,
)

// defaults that changed in v1.1.4 — installs that saved the old value (in
// either height) keep tracking the new default until the user picks a size
// that isn't Small; the nursery sensor should never end up tiny by accident
private val STALE_SAVED_SIZES = mapOf(
    "a:Temperature and Humidity sensor" to listOf(
        TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL),
        TileSizeCfg(TileWidth.SMALL, TileHeight.HALF),
    ),
    // v1.1.25: the purifier's Half height only made sense while the split-off
    // air-quality tile shared its column
    "a:Mi Air Purifier" to listOf(TileSizeCfg(TileWidth.SMALL, TileHeight.HALF)),
    // NOTE: v1.1.31 briefly listed the curtain, the roller and the two lights
    // here to force them onto new default sizes. Those entries are gone: they
    // were a one-time migration, and leaving them in meant a size the user
    // deliberately chose (or restored) was silently overridden forever.
)

data class YeelightCfg(val ip: String, val name: String)

// doorbell mode: the tile never connects on its own (kind to a battery cam)
// and the live view pops up automatically when the bell rings
data class CameraCfg(val name: String, val url: String, val doorbell: Boolean = false)

data class Prefs(
    // placeholder — every install needs to set its own backend host in Settings
    val serverUrl: String = "http://192.168.1.100:8090",
    val pollSeconds: Int = 3,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accent: Accent = Accent.AMBER,
    val density: Density = Density.DEFAULT,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val sortMode: SortMode = SortMode.AUTO,
    val keepScreenOn: Boolean = true,
    val fullscreen: Boolean = false,
    val showWeather: Boolean = true,
    val showClock: Boolean = true,
    val hapticFeedback: Boolean = true,
    val nightMode: Boolean = true,
    val nightStartHour: Int = 23,
    val nightEndHour: Int = 7,
    // nursery comfort band (°C) — drives the temp tile's colors and pill
    val comfortTempLow: Int = 18,
    val comfortTempHigh: Int = 22,
    // during night hours the theme goes dark even if set to Light/System —
    // separately toggleable so the Theme control isn't mysteriously "broken",
    // and independent of nightMode: wanting a dark theme after dark doesn't
    // mean wanting the screen blanked
    val nightDarkTheme: Boolean = true,
    // cut the backlight entirely at screenOffHour by locking the tablet.
    // Night mode only blanks the UI — a wall panel still glows all night.
    // Off by default: it needs a device-admin grant the user has to give.
    val screenOffEnabled: Boolean = false,
    val screenOffHour: Int = 1,
    // and wake it again in the morning — the tablet stays locked, so the panel
    // still needs unlocking; this only turns the display back on
    val screenOnEnabled: Boolean = true,
    val screenOnHour: Int = 7,
    val rooms: Map<String, Room> = emptyMap(),
    val yeelights: List<YeelightCfg> = emptyList(),
    val cameras: List<CameraCfg> = emptyList(),
    // explicit user-chosen tile order; empty means "use the automatic sort"
    val tileOrder: List<String> = emptyList(),
    val tileSizes: Map<String, TileSizeCfg> = emptyMap(),
    // GitHub-hosted manifest so the in-app updater works for any install, not
    // just ones on the original developer's LAN
    val updateCheckUrl: String = "https://raw.githubusercontent.com/galoiring/myhome/main/update.json",
    // highest layout revision pushed from the server that this panel has
    // already adopted — see DashboardViewModel.reconcileLayout
    val appliedLayoutRev: Int = 0,
) {
    /** Everything that decides how the panel is arranged, as JSON.
     *
     * These three live only in this tablet's DataStore — a wipe or a reinstall
     * loses an arrangement built by hand over months, and there's no way to
     * read it off a wall-mounted device. Parked on the dashboard server with
     * the rest of the settings, and shown in Settings so it can be copied. */
    fun layoutJson(): String = JSONObject()
        .put("rooms", JSONObject(rooms.mapValues { it.value.name }))
        .put("tileOrder", JSONArray(tileOrder))
        .put("tileSizes", JSONObject(tileSizes.mapValues {
            JSONObject().put("width", it.value.width.name).put("height", it.value.height.name)
        }))
        .toString()

    /** True when nothing has been arranged by hand yet — a fresh install, or
     *  one whose storage was wiped. Such a panel must never push its empties
     *  over a stored layout; it's the one that should be *restored* instead. */
    val layoutIsEmpty: Boolean
        get() = rooms.isEmpty() && tileOrder.isEmpty() && tileSizes.isEmpty()

    /** Inverse of [layoutJson]: a copy with that arrangement applied. Anything
     *  unparseable leaves the panel as it is — a corrupt blob on the server
     *  must not be able to wipe a working layout. */
    fun withLayoutJson(json: String): Prefs = try {
        val o = JSONObject(json)
        val r = o.optJSONObject("rooms")
        val restoredRooms = buildMap {
            r?.keys()?.forEach { k ->
                Room.entries.firstOrNull { it.name == r.getString(k) }?.let { put(k, it) }
            }
        }
        val ord = o.optJSONArray("tileOrder")
        val restoredOrder = (0 until (ord?.length() ?: 0)).map { ord!!.getString(it) }
        val sz = o.optJSONObject("tileSizes")
        val restoredSizes = buildMap {
            sz?.keys()?.forEach { k ->
                val e = sz.getJSONObject(k)
                put(k, TileSizeCfg(
                    TileWidth.entries.firstOrNull { it.name == e.optString("width") }
                        ?: TileWidth.MEDIUM,
                    TileHeight.entries.firstOrNull { it.name == e.optString("height") }
                        ?: TileHeight.NORMAL,
                ))
            }
        }
        copy(rooms = restoredRooms, tileOrder = restoredOrder, tileSizes = restoredSizes)
    } catch (_: Exception) { this }

    fun roomFor(key: String): Room? = rooms[key] ?: DEFAULT_ROOMS[key]
    fun sizeFor(key: String): TileSizeCfg {
        // a saved size equal to a pre-v1.1.4 default is stale state, not a
        // user choice — let the new default win; any other value is respected
        val saved = tileSizes[key]
        return if (saved != null && STALE_SAVED_SIZES[key]?.contains(saved) != true) saved
        else DEFAULT_SIZES[key] ?: TileSizeCfg()
    }
}

private val Context.dataStore by preferencesDataStore(name = "prefs")

class PrefsRepo(private val context: Context) {

    private object K {
        val serverUrl = stringPreferencesKey("server_url")
        val pollSeconds = intPreferencesKey("poll_seconds")
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val accent = stringPreferencesKey("accent")
        val density = stringPreferencesKey("density")
        val clockFormat = stringPreferencesKey("clock_format")
        val sortMode = stringPreferencesKey("sort_mode")
        val keepScreenOn = booleanPreferencesKey("keep_screen_on")
        val fullscreen = booleanPreferencesKey("fullscreen")
        val showWeather = booleanPreferencesKey("show_weather")
        val showClock = booleanPreferencesKey("show_clock")
        val hapticFeedback = booleanPreferencesKey("haptic_feedback")
        val nightMode = booleanPreferencesKey("night_mode")
        val nightStartHour = intPreferencesKey("night_start_hour")
        val nightEndHour = intPreferencesKey("night_end_hour")
        val comfortTempLow = intPreferencesKey("comfort_temp_low")
        val comfortTempHigh = intPreferencesKey("comfort_temp_high")
        val nightDarkTheme = booleanPreferencesKey("night_dark_theme")
        val screenOffEnabled = booleanPreferencesKey("screen_off_enabled")
        val screenOffHour = intPreferencesKey("screen_off_hour")
        val screenOnEnabled = booleanPreferencesKey("screen_on_enabled")
        val screenOnHour = intPreferencesKey("screen_on_hour")
        val rooms = stringPreferencesKey("rooms")
        val yeelights = stringPreferencesKey("yeelights")
        val cameras = stringPreferencesKey("cameras")
        val tileOrder = stringPreferencesKey("tile_order")
        val tileSizes = stringPreferencesKey("tile_sizes")
        val updateCheckUrl = stringPreferencesKey("update_check_url")
        val appliedLayoutRev = intPreferencesKey("applied_layout_rev")
    }

    private inline fun <reified E : Enum<E>> parse(v: String?, default: E): E =
        v?.let { s -> enumValues<E>().firstOrNull { it.name == s } } ?: default

    private fun parseRooms(v: String?): Map<String, Room> {
        if (v.isNullOrEmpty()) return emptyMap()
        return try {
            val o = JSONObject(v)
            buildMap {
                o.keys().forEach { k ->
                    Room.entries.firstOrNull { it.name == o.getString(k) }?.let { put(k, it) }
                }
            }
        } catch (_: Exception) { emptyMap() }
    }

    private fun parseYeelights(v: String?): List<YeelightCfg> {
        if (v.isNullOrEmpty()) return emptyList()
        return try {
            val a = JSONArray(v)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                YeelightCfg(o.getString("ip"), o.optString("name", "Yeelight"))
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun parseStringList(v: String?): List<String> {
        if (v.isNullOrEmpty()) return emptyList()
        return try {
            val a = JSONArray(v)
            (0 until a.length()).map { a.getString(it) }
        } catch (_: Exception) { emptyList() }
    }

    private fun parseTileSizes(v: String?): Map<String, TileSizeCfg> {
        if (v.isNullOrEmpty()) return emptyMap()
        return try {
            val o = JSONObject(v)
            buildMap {
                o.keys().forEach { k ->
                    val e = o.getJSONObject(k)
                    val width = TileWidth.entries.firstOrNull { it.name == e.optString("width") }
                        ?: TileWidth.MEDIUM
                    val height = TileHeight.entries.firstOrNull { it.name == e.optString("height") }
                        ?: TileHeight.NORMAL
                    put(k, TileSizeCfg(width, height))
                }
            }
        } catch (_: Exception) { emptyMap() }
    }

    private fun parseCameras(v: String?): List<CameraCfg> {
        if (v.isNullOrEmpty()) return emptyList()
        return try {
            val a = JSONArray(v)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                CameraCfg(
                    o.optString("name", "Camera"),
                    o.getString("url"),
                    o.optBoolean("doorbell", false),
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    val flow: Flow<Prefs> = context.dataStore.data.map { p ->
        Prefs(
            serverUrl = p[K.serverUrl] ?: Prefs().serverUrl,
            pollSeconds = p[K.pollSeconds] ?: 3,
            themeMode = parse(p[K.themeMode], ThemeMode.SYSTEM),
            dynamicColor = p[K.dynamicColor] ?: true,
            accent = parse(p[K.accent], Accent.AMBER),
            density = parse(p[K.density], Density.DEFAULT),
            clockFormat = parse(p[K.clockFormat], ClockFormat.SYSTEM),
            sortMode = parse(p[K.sortMode], SortMode.AUTO),
            keepScreenOn = p[K.keepScreenOn] ?: true,
            fullscreen = p[K.fullscreen] ?: false,
            showWeather = p[K.showWeather] ?: true,
            showClock = p[K.showClock] ?: true,
            hapticFeedback = p[K.hapticFeedback] ?: true,
            nightMode = p[K.nightMode] ?: true,
            nightStartHour = p[K.nightStartHour] ?: 23,
            nightEndHour = p[K.nightEndHour] ?: 7,
            comfortTempLow = p[K.comfortTempLow] ?: 18,
            comfortTempHigh = p[K.comfortTempHigh] ?: 22,
            nightDarkTheme = p[K.nightDarkTheme] ?: true,
            screenOffEnabled = p[K.screenOffEnabled] ?: false,
            screenOffHour = p[K.screenOffHour] ?: 1,
            screenOnEnabled = p[K.screenOnEnabled] ?: true,
            screenOnHour = p[K.screenOnHour] ?: 7,
            rooms = parseRooms(p[K.rooms]),
            yeelights = parseYeelights(p[K.yeelights]),
            cameras = parseCameras(p[K.cameras]),
            tileOrder = parseStringList(p[K.tileOrder]),
            tileSizes = parseTileSizes(p[K.tileSizes]),
            updateCheckUrl = p[K.updateCheckUrl] ?: Prefs().updateCheckUrl,
            appliedLayoutRev = p[K.appliedLayoutRev] ?: 0,
        )
    }

    suspend fun update(prefs: Prefs) {
        context.dataStore.edit { p ->
            p[K.serverUrl] = prefs.serverUrl
            p[K.pollSeconds] = prefs.pollSeconds
            p[K.themeMode] = prefs.themeMode.name
            p[K.dynamicColor] = prefs.dynamicColor
            p[K.accent] = prefs.accent.name
            p[K.density] = prefs.density.name
            p[K.clockFormat] = prefs.clockFormat.name
            p[K.sortMode] = prefs.sortMode.name
            p[K.keepScreenOn] = prefs.keepScreenOn
            p[K.fullscreen] = prefs.fullscreen
            p[K.showWeather] = prefs.showWeather
            p[K.showClock] = prefs.showClock
            p[K.hapticFeedback] = prefs.hapticFeedback
            p[K.nightMode] = prefs.nightMode
            p[K.nightStartHour] = prefs.nightStartHour
            p[K.nightEndHour] = prefs.nightEndHour
            p[K.comfortTempLow] = prefs.comfortTempLow
            p[K.comfortTempHigh] = prefs.comfortTempHigh
            p[K.nightDarkTheme] = prefs.nightDarkTheme
            p[K.screenOffEnabled] = prefs.screenOffEnabled
            p[K.screenOffHour] = prefs.screenOffHour
            p[K.screenOnEnabled] = prefs.screenOnEnabled
            p[K.screenOnHour] = prefs.screenOnHour
            p[K.rooms] = JSONObject(prefs.rooms.mapValues { it.value.name }).toString()
            p[K.yeelights] = JSONArray(prefs.yeelights.map {
                JSONObject().put("ip", it.ip).put("name", it.name)
            }).toString()
            p[K.cameras] = JSONArray(prefs.cameras.map {
                JSONObject().put("name", it.name).put("url", it.url)
                    .put("doorbell", it.doorbell)
            }).toString()
            p[K.tileOrder] = JSONArray(prefs.tileOrder).toString()
            p[K.tileSizes] = JSONObject(prefs.tileSizes.mapValues {
                JSONObject().put("width", it.value.width.name).put("height", it.value.height.name)
            }).toString()
            p[K.updateCheckUrl] = prefs.updateCheckUrl
            p[K.appliedLayoutRev] = prefs.appliedLayoutRev
        }
    }
}
