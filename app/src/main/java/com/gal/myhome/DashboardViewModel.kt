package com.gal.myhome

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gal.myhome.data.AIRQ_LABELS
import com.gal.myhome.data.Acc
import com.gal.myhome.data.Chr
import com.gal.myhome.data.Group
import com.gal.myhome.data.HomeApi
import com.gal.myhome.data.Prefs
import com.gal.myhome.data.PrefsRepo
import com.gal.myhome.data.SVC
import com.gal.myhome.data.ServerSettings
import com.gal.myhome.data.ShellyDevice
import com.gal.myhome.data.CameraCfg
import com.gal.myhome.data.DEFAULT_PAIRS
import com.gal.myhome.data.DEFAULT_VERTICAL_COVERS
import com.gal.myhome.data.DEFAULT_WIDTH_FACTORS
import com.gal.myhome.data.Room
import com.gal.myhome.data.TileHeight
import com.gal.myhome.data.TileSizeCfg
import com.gal.myhome.data.TileWidth
import com.gal.myhome.data.SortMode
import com.gal.myhome.data.Svc
import com.gal.myhome.data.T
import com.gal.myhome.data.Target
import com.gal.myhome.data.Charging
import com.gal.myhome.data.Health
import com.gal.myhome.data.Tesla
import com.gal.myhome.data.UpdateClient
import com.gal.myhome.data.UpdateInfo
import com.gal.myhome.data.Weather
import com.gal.myhome.data.YeelightClient
import com.gal.myhome.data.YlFound
import com.gal.myhome.data.YlState
import com.gal.myhome.data.asBool
import com.gal.myhome.data.asDouble
import com.gal.myhome.data.kelvinToWarmth
import com.gal.myhome.data.warmthToKelvin
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

/* ---------- UI models ---------- */

enum class TileKind { LIGHT, AC, PURIFIER, FAN, OUTLET, SWITCH, SENSOR, CURTAIN, CAMERA, OTHER }
enum class SensorKind { TEMP, HUMIDITY, AIR_QUALITY, PM25, OCCUPANCY, MOTION, FILTER }

// routes a control to a LAN Yeelight instead of the HomeKit API
data class YlRef(val ip: String, val prop: String) // "bright" | "ct" | "moon"

sealed interface Control
data class SliderCtl(
    val id: String, val label: String, val unit: String,
    val min: Float, val max: Float, val step: Float, val value: Float,
    val warm: Boolean, val targets: List<Target>,
    val yl: YlRef? = null,
) : Control

data class SegCtl(
    val id: String, val options: List<Pair<Int, String>>, val value: Int?,
    val targets: List<Target>,
    // some presets are two settings at once — the purifier's Turbo is manual
    // mode AND full fan — so an option can carry a second write
    val alsoTargets: List<Target> = emptyList(),
    val alsoValues: Map<Int, Any> = emptyMap(),
) : Control

data class StepCtl(
    val id: String, val label: String, val value: Double,
    val min: Double, val max: Double, val step: Double, val targets: List<Target>,
) : Control

// window covering position; value is % open, fabric drawn anchored left (opens right→left)
data class CurtainCtl(
    val id: String, val value: Float, val targets: List<Target>,
    // a Shelly 2.5 in roller mode isn't on the HAP bridge, so its position is
    // written straight to the dashboard server instead of to characteristics
    val shelly: ShellyRef? = null,
    // a roller shutter travels up and down, not sideways: the tile draws the
    // slats descending from the top and takes an up/down drag. Same position
    // scale either way — 100 is fully open
    val vertical: Boolean = false,
) : Control

data class ChipUi(
    val id: String, val label: String, val on: Boolean,
    val isActive: Boolean, val targets: List<Target>,
    val yl: YlRef? = null,
)

// moonlight/nightlight mode — HAP tiles drive the light's mode switch
// services, pure-LAN Yeelight tiles go through YlRef instead
data class MoonUi(
    val on: Boolean,
    val onTargets: List<Target>,
    val offTargets: List<Target>,
    val yl: YlRef? = null,
)

// live = the service's StatusActive says the reading is real. An unreachable
// device still answers HAP with zeros, so a dead purifier used to render as a
// confident "0 µg/m³ · Good"; when live is false the value is already "—" and
// the UI drops the status band instead of inventing one
data class SensorUi(
    val kind: SensorKind,
    val value: String,
    val unit: String,
    val live: Boolean = true,
)

data class ShellyRef(val ip: String, val compId: Int, val compType: String)

data class TileUi(
    val key: String,
    val name: String,
    val sub: String,
    val kind: TileKind,
    val isOn: Boolean,
    val canToggle: Boolean,
    val hidden: Boolean,
    val isGroup: Boolean,
    val origNames: List<String>,
    val controls: List<Control>,
    val chips: List<ChipUi>,
    val sensors: List<SensorUi>,
    val shelly: ShellyRef?,
    val toggleTargets: List<Target>,
    val toggleIsActive: Boolean,
    val yeelight: String? = null,
    val camera: CameraCfg? = null,
    // every sensor service on the accessory reports StatusActive false — the
    // device is unreachable, so its readings and controls are meaningless
    val notReporting: Boolean = false,
    val room: Room? = null,
    val width: TileWidth = TileWidth.MEDIUM,
    val height: TileHeight = TileHeight.NORMAL,
    // fine ±% width trim on top of the unit width (see DEFAULT_WIDTH_FACTORS)
    val widthFactor: Float = 1f,
    val modeControl: SegCtl? = null,
    // brightness pulled out of `controls`: the whole card acts as the dimmer
    val dimmer: SliderCtl? = null,
    val moon: MoonUi? = null,
)

data class UiState(
    val tiles: List<TileUi> = emptyList(),
    val weather: Weather? = null,
    val powerW: Double? = null,
    // null until the server reports one (or forever, if it has no TeslaMate)
    val tesla: Tesla? = null,
    val health: Health? = null,
    val charging: Charging? = null,
    // epoch ms of the last doorbell press, 0 = never
    val ringAt: Long = 0L,
    val offline: Boolean = false,
    val loaded: Boolean = false,
)

private const val TOUCH_HOLD_MS = 5000L

// Yeelight LAN quota is ~60 commands/minute per bulb; a manual toggle or drag
// still goes out immediately, this only paces the background state reads
private const val YL_POLL_MS = 12_000L

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data object Downloading : UpdateState
    data class Error(val message: String) : UpdateState
}

class DashboardViewModel(app: Application) : AndroidViewModel(app) {

    private val api = HomeApi()
    private val ylClient = YeelightClient()
    private val updateClient = UpdateClient()
    val prefsRepo = PrefsRepo(app)
    val prefs = prefsRepo.flow.stateIn(viewModelScope, SharingStarted.Eagerly, Prefs())

    var ui by mutableStateOf(UiState())
        private set

    var updateState by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    // latest full history dump (name|kind -> [ts, value]), refreshed every
    // few minutes for the sensor-tile sparklines
    var histories by mutableStateOf<Map<String, List<Pair<Long, Double>>>>(emptyMap())
        private set

    private var accs: List<Acc> = emptyList()
    private var shellyDevs: List<ShellyDevice> = emptyList()
    private var ylStates: Map<String, YlState?> = emptyMap()
    private var ringAt = 0L
    var serverSettings = ServerSettings()
        private set

    // optimistic values applied on top of server state; key -> (value, timestamp)
    private val overrides = ConcurrentHashMap<String, Pair<Any, Long>>()
    private val settingsLoaded = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            refreshServerSettings()
            // re-checked on a loop, not once: a layout staged on the server
            // lands within a minute without an update or a restart, and a
            // failed first fetch just retries instead of deciding anything
            launch {
                while (true) {
                    val ok = reconcileLayout()
                    delay(if (ok) 60_000L else 10_000L)
                }
            }
            launch { pollLoop() }
            launch { weatherLoop() }
            launch { historyLoop() }
            launch { teslaLoop() }
            launch { healthLoop() }
            launch { chargingLoop() }
            // prefs changes (rooms, sort, yeelights, cameras) reshape tiles immediately
            launch { prefs.collect { if (ui.loaded) rebuild(ui.offline) } }
            launch { checkForUpdate() }
        }
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            updateState = UpdateState.Checking
            val info = updateClient.checkForUpdate(prefs.value.updateCheckUrl)
            updateState = when {
                info == null -> UpdateState.Error("Couldn't reach the update server")
                info.versionCode <= BuildConfig.VERSION_CODE -> UpdateState.Idle
                else -> UpdateState.Available(info)
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val available = updateState as? UpdateState.Available ?: return
        viewModelScope.launch {
            updateState = UpdateState.Downloading
            val context = getApplication<Application>()
            val file = updateClient.downloadApk(available.info.url, context.cacheDir)
            if (file == null) {
                updateState = UpdateState.Error("Download failed")
                return@launch
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            context.startActivity(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            updateState = UpdateState.Idle
        }
    }

    fun updatePrefs(p: Prefs) {
        viewModelScope.launch {
            if (p.layoutJson() != prefs.value.layoutJson()) {
                lastLocalLayoutEdit = System.currentTimeMillis()
            }
            prefsRepo.update(p)
            syncLayout(p)
        }
    }

    // a layout edit made on this panel is on its way up to the server; don't
    // let the reconcile loop "adopt" the server's older copy over it meanwhile
    private var lastLocalLayoutEdit = 0L

    // the panel's arrangement lives only in this tablet's DataStore, where a
    // wipe loses it and nothing can read it off the wall. Park a copy on the
    // dashboard server whenever it changes — cheap, since it only fires when
    // a room, an order or a size actually moved
    private var lastLayoutJson: String? = null

    /** Startup reconcile between this panel's arrangement and the stored one.
     *
     * An arranged panel uploads its layout without waiting to be touched, and
     * a panel with nothing arranged — a fresh install, or one that was wiped —
     * takes the stored one back. Whichever side actually has a layout wins;
     * when both are empty there is nothing to do, and when both have one the
     * tablet in front of you is the authority. */
    /** Keep this panel's layout in step with the server's.
     *
     * The SERVER is the source of truth for the arrangement. It used to be the
     * panel, and that model could not be made to work: a panel with a stale
     * layout uploaded it at every start, so a corrected layout staged on the
     * server was overwritten before it was ever shown — and a failed first
     * fetch right after an update made the panel think the server was empty
     * and upload its old arrangement even over a layout it had been told to
     * adopt. Now:
     *   - the server has a layout      -> this panel adopts it
     *   - the server has none, we do   -> ours is uploaded (backup / first run)
     *   - no answer from the server    -> decide nothing, retry soon
     * Edits made in this panel's Settings still upload immediately through
     * syncLayout, so they become the server's copy and survive this loop.
     * Returns whether the server answered. */
    private suspend fun reconcileLayout(): Boolean {
        val fresh = try { api.settings() } catch (_: Exception) { return false }
        val p = try { prefsRepo.flow.first() } catch (_: Exception) { return false }
        val stored = p.withLayoutJson(fresh.layoutRaw)
        when {
            !stored.layoutIsEmpty -> {
                val recentLocalEdit = System.currentTimeMillis() - lastLocalLayoutEdit < 30_000L
                if (!recentLocalEdit && stored.layoutJson() != p.layoutJson()) {
                    prefsRepo.update(stored)
                    lastLayoutJson = stored.layoutJson()
                }
            }
            !p.layoutIsEmpty -> syncLayout(p)
        }
        return true
    }

    /** Pull the layout the server is holding onto this panel, replacing the
     *  local one. The startup reconcile only restores when the panel has
     *  nothing of its own, which is right for a fresh install but no help when
     *  a panel HAS a layout and it is the wrong one — after a device is
     *  replaced, say, and its tiles are filed under an id that no longer
     *  exists. Returns false if the server has no layout to give. */
    suspend fun restoreLayoutFromServer(): Boolean {
        return try {
            val fresh = api.settings()
            serverSettings = fresh
            val p = prefsRepo.flow.first()
            val restored = p.withLayoutJson(fresh.layoutRaw)
            if (restored.layoutIsEmpty) return false
            prefsRepo.update(restored)
            lastLayoutJson = restored.layoutJson()
            rebuild(ui.offline)
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun syncLayout(p: Prefs) {
        // a panel that has never been arranged must not overwrite a stored
        // layout with its empties — otherwise installing on a second tablet
        // and touching any setting wipes the copy the first one saved
        if (p.layoutIsEmpty) return
        val json = p.layoutJson()
        if (json == lastLayoutJson || json == serverSettings.layoutRaw) return
        lastLayoutJson = json
        try {
            val fresh = api.settings()
            fresh.layoutRaw = json
            api.saveSettings(fresh)
            serverSettings = fresh
        } catch (_: Exception) { lastLayoutJson = null }
    }

    private suspend fun refreshServerSettings() {
        api.baseUrl = prefs.value.serverUrl
        try {
            serverSettings = api.settings()
            settingsLoaded.value = true
        } catch (_: Exception) { /* defaults; retried after next save */ }
    }

    private suspend fun pollLoop() {
        while (true) {
            api.baseUrl = prefs.value.serverUrl
            try {
                coroutineScope {
                    val a = async { api.accessories() }
                    val s = async { try { api.shelly() } catch (_: Exception) { shellyDevs } }
                    val d = async { try { api.doorbellRing() } catch (_: Exception) { ringAt } }
                    // Yeelights are independent of the server; state() returns
                    // null on error. They get a slower cadence than the HAP
                    // poll: each read is a fresh TCP connection against a
                    // device quota of ~60 commands/minute, so polling every
                    // 3s spent a third of the budget just asking the bulb how
                    // it was — and these bulbs wedge when pushed
                    val pollYl = System.currentTimeMillis() - lastYlAt >= YL_POLL_MS
                    val y = if (pollYl) prefs.value.yeelights.map { cfg ->
                        async { cfg.ip to ylClient.state(cfg.ip) }
                    } else emptyList()
                    accs = a.await()
                    shellyDevs = s.await()
                    ringAt = d.await()
                    if (pollYl) {
                        ylStates = y.awaitAll().toMap()
                        lastYlAt = System.currentTimeMillis()
                    }
                }
                if (!settingsLoaded.value) refreshServerSettings()
                pruneOverrides()
                rebuild(offline = false)
                // after a doze the 10-min weather loop may not have ticked for
                // hours — the fast poll nudges it so the header recovers
                // seconds after the tablet wakes instead of showing 2am data
                if (System.currentTimeMillis() - lastWeatherAt > 10 * 60 * 1000L) {
                    viewModelScope.launch { fetchWeatherNow() }
                }
            } catch (_: Exception) {
                ui = ui.copy(offline = true)
            }
            delay(prefs.value.pollSeconds * 1000L)
        }
    }

    @Volatile
    private var lastWeatherAt = 0L

    @Volatile
    private var lastYlAt = 0L

    private suspend fun fetchWeatherNow() {
        try {
            // fetch first, copy after: ui.copy(x = api.x()) reads ui before the
            // request suspends, then writes that old state back over whatever
            // the other loops loaded in the meantime
            val w = api.weather()
            ui = ui.copy(weather = w)
            lastWeatherAt = System.currentTimeMillis()
        } catch (_: Exception) { /* retry next cycle */ }
    }

    private suspend fun weatherLoop() {
        while (true) {
            api.baseUrl = prefs.value.serverUrl
            fetchWeatherNow()
            delay(10 * 60 * 1000L)
        }
    }

    suspend fun history(): Map<String, List<Pair<Long, Double>>> = api.history()

    // the server refreshes its own TeslaMate copy every 60s, so asking more
    // often than that only re-reads the same cache
    private suspend fun teslaLoop() {
        while (true) {
            api.baseUrl = prefs.value.serverUrl
            // every other loop in here guards its body; this one didn't, so a
            // single malformed response (a captive-portal page, a half-written
            // body, anything that upset JSONObject) killed the coroutine and
            // the chip stayed missing until the app was restarted
            try {
                val t = api.tesla() // before reading ui, see fetchWeatherNow
                ui = ui.copy(tesla = t)
            } catch (_: Exception) { /* keep the last reading; retry next tick */ }
            delay(60 * 1000L)
        }
    }

    private suspend fun healthLoop() {
        while (true) {
            api.baseUrl = prefs.value.serverUrl
            try {
                // a failed read keeps the last one: the header's "offline"
                // label already says the server is unreachable
                api.health()?.let { ui = ui.copy(health = it) }
            } catch (_: Exception) { /* retry next tick */ }
            delay(30 * 1000L)
        }
    }

    private suspend fun chargingLoop() {
        while (true) {
            api.baseUrl = prefs.value.serverUrl
            try {
                api.charging()?.let { ui = ui.copy(charging = it) }
            } catch (_: Exception) { /* retry next tick */ }
            delay(if (ui.charging == null) 60 * 1000L else 10 * 60 * 1000L)
        }
    }

    // periodic snapshot of the same history the HistorySheet fetches on
    // demand — feeds the always-visible sparklines on sensor tiles
    private suspend fun historyLoop() {
        while (true) {
            if (!ui.loaded) {
                delay(5_000L)
                continue
            }
            api.baseUrl = prefs.value.serverUrl
            try {
                histories = api.history(hours = 24)
            } catch (_: Exception) { /* older server — retry next cycle */ }
            delay(5 * 60 * 1000L)
        }
    }

    suspend fun cameraSnapshot(rtspUrl: String): ByteArray = api.snapshot(rtspUrl)

    suspend fun cameraSnapshotCached(rtspUrl: String): HomeApi.Snapshot? =
        api.snapshotCached(rtspUrl)

    private fun pruneOverrides() {
        val now = System.currentTimeMillis()
        overrides.entries.removeIf { now - it.value.second > TOUCH_HOLD_MS }
    }

    /* ---------- actions ---------- */

    private fun override(key: String, value: Any) {
        overrides[key] = value to System.currentTimeMillis()
    }

    fun sendChars(targets: List<Target>, value: Any) {
        for (t in targets) override("${t.aid}.${t.iid}", value)
        rebuild(ui.offline)
        viewModelScope.launch {
            try { api.setChars(targets, value) } catch (_: Exception) { /* next poll restores truth */ }
        }
    }

    fun toggleMoon(tile: TileUi) = setMoon(tile, !(tile.moon?.on ?: false))

    /** Explicit on/off, so the brightness drag can enter and leave moonlight
     * without having to know which state it's currently in. */
    fun setMoon(tile: TileUi, on: Boolean) {
        val m = tile.moon ?: return
        if (m.yl != null) {
            setYeelight(m.yl, on)
            return
        }
        when {
            on -> sendChars(m.onTargets, true)
            // day/night mode pairs: leaving moonlight means turning day mode
            // on; the pill reads the night switch, so pin it off optimistically
            m.offTargets.isNotEmpty() -> {
                for (t in m.onTargets) override("${t.aid}.${t.iid}", false)
                sendChars(m.offTargets, true)
            }
            else -> sendChars(m.onTargets, false)
        }
    }

    fun setYeelight(ref: YlRef, value: Any) {
        override("ylk:${ref.ip}:${ref.prop}", value)
        rebuild(ui.offline)
        viewModelScope.launch {
            when (ref.prop) {
                "bright" -> ylClient.setBright(ref.ip, (value as Number).toInt())
                "ct" -> ylClient.setCtKelvin(ref.ip, warmthToKelvin((value as Number).toInt()))
                "moon" -> ylClient.setMoonlight(ref.ip, value as Boolean)
            }
        }
    }

    suspend fun discoverYeelights(): List<YlFound> = ylClient.discover()

    fun setRoom(key: String, room: Room) {
        val p = prefs.value
        updatePrefs(p.copy(rooms = p.rooms + (key to room)))
        rebuild(ui.offline)
    }

    fun setTileWidth(key: String, width: TileWidth) {
        val p = prefs.value
        val cfg = p.sizeFor(key).copy(width = width)
        updatePrefs(p.copy(tileSizes = p.tileSizes + (key to cfg)))
        rebuild(ui.offline)
    }

    fun setTileHeight(key: String, height: TileHeight) {
        val p = prefs.value
        val cfg = p.sizeFor(key).copy(height = height)
        updatePrefs(p.copy(tileSizes = p.tileSizes + (key to cfg)))
        rebuild(ui.offline)
    }

    /** Reorders tiles for manual layout control; captures the current full
     * order on first use so every tile has an explicit position from then on. */
    fun moveTile(key: String, delta: Int) {
        val order = ui.tiles.map { it.key }.toMutableList()
        val from = order.indexOf(key)
        if (from < 0) return
        val to = (from + delta).coerceIn(0, order.size - 1)
        if (to == from) return
        order.removeAt(from)
        order.add(to, key)
        updatePrefs(prefs.value.copy(tileOrder = order))
    }

    fun setShellyPos(ref: ShellyRef, pos: Int) {
        override("sp:s:${ref.ip}:${ref.compId}", pos)
        rebuild(ui.offline)
        viewModelScope.launch {
            try { api.setShellyPos(ref.ip, ref.compId, pos) } catch (_: Exception) { }
        }
    }

    fun toggleTile(tile: TileUi) {
        if (tile.yeelight != null) {
            val on = !tile.isOn
            override("ylk:${tile.yeelight}:power", on)
            rebuild(ui.offline)
            viewModelScope.launch { ylClient.setPower(tile.yeelight, on) }
        } else if (tile.shelly != null) {
            val on = !tile.isOn
            override("sk:${tile.key}", on)
            rebuild(ui.offline)
            viewModelScope.launch {
                try {
                    api.setShelly(tile.shelly.ip, tile.shelly.compId, tile.shelly.compType, on)
                } catch (_: Exception) { }
            }
        } else if (tile.toggleTargets.isNotEmpty()) {
            val on = !tile.isOn
            override("main:${tile.key}", on)
            sendChars(tile.toggleTargets, if (tile.toggleIsActive) (if (on) 1 else 0) else on)
        }
    }

    /* ---------- server-settings edits (kept in sync with the web dashboard) ---------- */

    fun renameTile(tile: TileUi, newName: String) = editSettings {
        if (newName.isBlank()) it.names.remove(tile.key) else it.names[tile.key] = newName.trim()
    }

    fun setTileHidden(tile: TileUi, hidden: Boolean) = editSettings {
        if (hidden) { if (!it.hidden.contains(tile.key)) it.hidden.add(tile.key) }
        else it.hidden.remove(tile.key)
    }

    fun createGroup(name: String, memberOrigNames: List<String>) = editSettings {
        it.groups.add(Group(name.ifBlank { "Group" }, memberOrigNames))
    }

    fun ungroup(tile: TileUi) = editSettings { s ->
        s.groups.removeIf { g -> "g:" + g.members.sorted().joinToString("|") == tile.key }
        s.names.remove(tile.key)
    }

    private fun editSettings(edit: (ServerSettings) -> Unit) {
        // apply locally first so the tile reacts instantly…
        edit(serverSettings)
        rebuild(ui.offline)
        viewModelScope.launch {
            try {
                // …but save onto a *fresh* copy where possible: the in-memory
                // one was fetched at startup and may be hours old, so posting
                // it wholesale reverts anything another client changed since.
                // If the refetch fails, keep the already-edited local copy —
                // re-running `edit` on it would double a non-idempotent edit
                // such as createGroup
                val fresh = try { api.settings().also(edit) } catch (_: Exception) { serverSettings }
                serverSettings = fresh
                api.saveSettings(fresh)
                serverSettings = api.settings()
            } catch (_: Exception) { }
            rebuild(ui.offline)
        }
    }

    /* ---------- building tiles ---------- */

    private fun chrValue(aid: Int, c: Chr): Any? =
        overrides["$aid.${c.iid}"]?.first ?: c.value

    private fun rebuild(offline: Boolean) {
        val tiles = buildTiles()
        ui = ui.copy(
            tiles = tiles,
            powerW = totalPowerW(),
            ringAt = ringAt,
            offline = offline,
            loaded = true,
        )
    }

    // only Shelly devices report power, so this is "everything metered", not
    // a true whole-home number — still useful as a live activity signal
    private fun totalPowerW(): Double? {
        if (shellyDevs.isEmpty()) return null
        return shellyDevs.sumOf { d -> d.comps.sumOf { if (it.state) it.apower else 0.0 } }
    }

    private fun buildTiles(): List<TileUi> {
        val list = mutableListOf<TileUi>()
        val accsFiltered = accs.filter { it.aid != 1 }
        val byOrig = accsFiltered.associateBy { it.origName }
        val used = mutableSetOf<Int>()

        for (g in serverSettings.groups) {
            val members = g.members.mapNotNull { byOrig[it] }
            if (members.size < 2) continue
            members.forEach { used.add(it.aid) }
            val key = "g:" + g.members.sorted().joinToString("|")
            list.add(buildDeviceTile(key, serverSettings.names[key] ?: g.name, members, isGroup = true))
        }
        for (acc in accsFiltered) {
            if (acc.aid in used) continue
            val key = "a:${acc.origName}"
            list.add(buildDeviceTile(key, serverSettings.names[key] ?: acc.origName, listOf(acc), isGroup = false))
        }
        for (dev in shellyDevs) {
            for (c in dev.comps) {
                // keyed by device identity, not address: see ShellyDevice.id
                val key = "s:${dev.id ?: dev.ip}:${c.id}"
                if (c.pos != null) {
                    // window covering: position, not on/off
                    val pos = (overrides["sp:$key"]?.first as? Number)?.toFloat() ?: c.pos.toFloat()
                    list.add(TileUi(
                        key = key,
                        name = serverSettings.names[key] ?: c.name ?: dev.name ?: "Shutter",
                        sub = "${pos.roundToInt()}% open",
                        kind = TileKind.CURTAIN,
                        isOn = false,
                        canToggle = false,
                        hidden = key in serverSettings.hidden,
                        isGroup = false,
                        origNames = emptyList(),
                        controls = listOf(
                            CurtainCtl(
                                "$key:pos", pos, emptyList(), ShellyRef(dev.ip, c.id, c.type),
                                vertical = key in DEFAULT_VERTICAL_COVERS,
                            ),
                        ),
                        chips = emptyList(),
                        sensors = emptyList(),
                        shelly = null,
                        toggleTargets = emptyList(),
                        toggleIsActive = false,
                    ))
                    continue
                }
                val on = (overrides["sk:$key"]?.first as? Boolean) ?: c.state
                val sub = if (on) {
                    "On" + (if (c.apower > 1) " · ${c.apower.roundToInt()} W" else "")
                } else "Off"
                list.add(TileUi(
                    key = key,
                    name = serverSettings.names[key] ?: c.name ?: dev.name ?: "Shelly",
                    sub = sub,
                    kind = TileKind.LIGHT,
                    isOn = on,
                    canToggle = true,
                    hidden = key in serverSettings.hidden,
                    isGroup = false,
                    origNames = emptyList(),
                    controls = emptyList(),
                    chips = emptyList(),
                    sensors = emptyList(),
                    shelly = ShellyRef(dev.ip, c.id, c.type),
                    toggleTargets = emptyList(),
                    toggleIsActive = false,
                ))
            }
        }

        val p = prefs.value
        for (cfg in p.yeelights) {
            val key = "y:${cfg.ip}"
            val st = ylStates[cfg.ip]
            val on = (overrides["ylk:${cfg.ip}:power"]?.first as? Boolean) ?: st?.power ?: false
            val bright = (overrides["ylk:${cfg.ip}:bright"]?.first as? Number)?.toInt()
                ?: st?.bright ?: 0
            val warmth = (overrides["ylk:${cfg.ip}:ct"]?.first as? Number)?.toInt()
                ?: st?.let { kelvinToWarmth(it.ctK) } ?: 50
            val moon = (overrides["ylk:${cfg.ip}:moon"]?.first as? Boolean)
                ?: st?.moonlight ?: false
            list.add(TileUi(
                key = key,
                name = serverSettings.names[key] ?: cfg.name,
                sub = when {
                    st == null -> "Unreachable · enable LAN Control?"
                    on -> "$bright%"
                    else -> "Off"
                },
                kind = TileKind.LIGHT,
                isOn = on,
                canToggle = true,
                hidden = key in serverSettings.hidden,
                isGroup = false,
                origNames = listOf(cfg.name),
                dimmer = SliderCtl("$key:bright", "Brightness", "%", 1f, 100f, 1f,
                    bright.toFloat(), false, emptyList(), YlRef(cfg.ip, "bright")),
                controls = listOf(
                    SliderCtl("$key:ct", "Warmth", "", 0f, 100f, 1f,
                        warmth.toFloat(), true, emptyList(), YlRef(cfg.ip, "ct")),
                ),
                chips = emptyList(),
                moon = if (st?.moonSupported == true)
                    MoonUi(moon, emptyList(), emptyList(), YlRef(cfg.ip, "moon"))
                else null,
                sensors = emptyList(),
                shelly = null,
                toggleTargets = emptyList(),
                toggleIsActive = false,
                yeelight = cfg.ip,
            ))
        }
        for (cfg in p.cameras) {
            val key = "c:${cfg.name}"
            list.add(TileUi(
                key = key,
                name = serverSettings.names[key] ?: cfg.name,
                sub = if (cfg.doorbell) "Opens on ring · tap to peek" else "Tap for live view",
                kind = TileKind.CAMERA,
                isOn = false,
                canToggle = false,
                hidden = key in serverSettings.hidden,
                isGroup = false,
                origNames = listOf(cfg.name),
                controls = emptyList(),
                chips = emptyList(),
                sensors = emptyList(),
                shelly = null,
                toggleTargets = emptyList(),
                toggleIsActive = false,
                camera = cfg,
            ))
        }

        // split the purifier's air-quality reading into its own tile so the
        // controls tile stays short — a combined tile needed inside-scrolling
        // to reach the reading, which defeats the point of a compact size
        val split = mutableListOf<TileUi>()
        for (t in list) {
            if (t.kind == TileKind.PURIFIER && t.sensors.isNotEmpty()) {
                split.add(t.copy(sensors = emptyList()))
                split.add(TileUi(
                    key = "${t.key}:aq",
                    // the row-level room label already gives context, so the
                    // parent device name would just make this wrap
                    name = serverSettings.names["${t.key}:aq"] ?: "Air Quality",
                    sub = "",
                    kind = TileKind.SENSOR,
                    isOn = false,
                    canToggle = false,
                    hidden = t.hidden,
                    isGroup = false,
                    origNames = t.origNames,
                    controls = emptyList(),
                    chips = emptyList(),
                    sensors = t.sensors,
                    shelly = null,
                    toggleTargets = emptyList(),
                    toggleIsActive = false,
                    notReporting = t.notReporting,
                ))
            } else {
                split.add(t)
            }
        }

        val tagged = split.map {
            // a doorbell tile only ever shows a cached frame, so it defaults
            // to a small (but full-height, so no orphan half-cell) block; a
            // saved Medium/Normal is just the old default echoed back, so only
            // a deliberately different size set in Settings wins (key can't go
            // in DEFAULT_SIZES — it embeds the user-chosen camera name). An
            // unassigned camera joins the living-room row instead of sitting
            // in a lonely trailing row
            val saved = p.tileSizes[it.key]
            val size = if (it.camera?.doorbell == true && (saved == null || saved == TileSizeCfg()))
                TileSizeCfg(TileWidth.SMALL, TileHeight.NORMAL)
            else p.sizeFor(it.key)
            // a split-off sensor tile ("…:aq") has no room key of its own, so
            // it used to fall out of its parent's room row and land in the
            // unassigned trailing row — where the room label the tile's short
            // name relies on for context isn't there either
            val parentKey = it.key.substringBeforeLast(":aq", "")
            val room = p.roomFor(it.key)
                ?: parentKey.takeIf { k -> k.isNotEmpty() }?.let(p::roomFor)
                ?: if (it.camera != null) Room.LIVING else null
            val factor = if (it.camera?.doorbell == true) 1.15f
            else DEFAULT_WIDTH_FACTORS[it.key] ?: 1f
            it.copy(room = room, width = size.width, height = size.height, widthFactor = factor)
        }
        // an explicit user reorder always wins; new tiles not yet placed sort to the end
        if (p.tileOrder.isNotEmpty()) {
            val orderIndex = p.tileOrder.withIndex().associate { (i, k) -> k to i }
            // pairs still apply: a saved order predates them and would other-
            // wise leave the two window coverings rows apart again
            return pairUp(tagged.sortedBy { orderIndex[it.key] ?: Int.MAX_VALUE })
        }
        val weight: (TileUi) -> Int = { t ->
            when {
                t.isGroup -> -1
                t.kind == TileKind.LIGHT -> 0
                t.kind == TileKind.AC || t.kind == TileKind.PURIFIER -> 1
                // camera right after the purifier group, per the wall layout
                t.kind == TileKind.CAMERA -> 2
                t.kind == TileKind.SWITCH || t.kind == TileKind.OUTLET -> 2
                else -> 3
            }
        }
        return when (p.sortMode) {
            SortMode.AUTO -> pairUp(tagged.sortedWith(
                compareBy({ it.room?.priority ?: 5 }, { weight(it) })
            ))
            SortMode.NAME -> tagged.sortedBy { it.name.lowercase() }
        }
    }

    /** Pull each paired tile up beside its partner and into its row, so the
     * grid's column packer can stack them. Without this they are ordered by
     * room and kind and can land rows apart — see DEFAULT_PAIRS. */
    private fun pairUp(tiles: List<TileUi>): List<TileUi> {
        var out = tiles
        for ((firstKey, secondKey) in DEFAULT_PAIRS) {
            val a = out.indexOfFirst { it.key == firstKey }
            val b = out.indexOfFirst { it.key == secondKey }
            if (a < 0 || b < 0) continue
            val moved = out[b].copy(room = out[a].room)
            val rest = out.filterIndexed { i, _ -> i != b }
            val at = rest.indexOfFirst { it.key == firstKey }
            out = rest.toMutableList().apply { add(at + 1, moved) }
        }
        return out
    }

    private fun tileKind(acc: Acc): TileKind {
        val types = acc.services.map { it.type }
        return when {
            SVC.LIGHT in types -> TileKind.LIGHT
            SVC.HC in types -> TileKind.AC
            SVC.AP in types -> TileKind.PURIFIER
            SVC.FAN in types || SVC.FAN2 in types -> TileKind.FAN
            SVC.OUTLET in types -> TileKind.OUTLET
            SVC.SWITCH in types -> TileKind.SWITCH
            SVC.WC in types -> TileKind.CURTAIN
            SVC.TEMP in types || SVC.HUM in types -> TileKind.SENSOR
            else -> TileKind.OTHER
        }
    }

    // matching characteristic in each member: same service type, same occurrence
    // index of that service type, same characteristic type
    private fun targetsFor(members: List<Acc>, svcType: String, svcOcc: Int, chType: String): List<Target> {
        val out = mutableListOf<Target>()
        for (m in members) {
            var occ = 0
            for (s in m.services) {
                if (s.type != svcType) continue
                if (occ == svcOcc) {
                    s.ch(chType)?.let { out.add(Target(m.aid, it.iid)) }
                    break
                }
                occ++
            }
        }
        return out
    }

    private fun svcName(svc: Svc, fallback: String): String =
        svc.ch(T.NAME)?.value as? String ?: fallback

    private fun buildDeviceTile(key: String, name: String, members: List<Acc>, isGroup: Boolean): TileUi {
        val acc = members[0]
        val controls = mutableListOf<Control>()
        val chips = mutableListOf<ChipUi>()
        val sensors = mutableListOf<SensorUi>()
        var toggleTargets = emptyList<Target>()
        var toggleIsActive = false
        var modeCtl: SegCtl? = null
        var mainToggleSet = false
        var moonOn = false
        var moonOnTargets = emptyList<Target>()
        var moonOffTargets = emptyList<Target>()
        var onAny = false
        // StatusActive across the accessory's sensor services: present but
        // uniformly false means the whole device is offline, not just one probe
        var anyStatusActive = false
        var allStatusInactive = true
        val subParts = mutableListOf<String>()
        val occCount = mutableMapOf<String, Int>()
        val hasMultipleLights = acc.services.count { it.type == SVC.LIGHT } > 1

        for (svc in acc.services) {
            if (svc.type == SVC.INFO || svc.type == SVC.PROTO) continue
            val svcOcc = occCount[svc.type] ?: 0
            occCount[svc.type] = svcOcc + 1
            fun tg(chType: String) = targetsFor(members, svc.type, svcOcc, chType)
            fun cid(c: Chr) = "${acc.aid}.${c.iid}"

            val on = svc.ch(T.ON)
            val active = svc.ch(T.ACTIVE)

            if ((svc.type == SVC.SWITCH || svc.type == SVC.OUTLET || svc.type == SVC.FAN) && mainToggleSet && on != null) {
                // Yeelight ceiling lights expose moonlight as extra switch
                // services ("Moonlight Mode", or "Mode Day"/"Mode Night") —
                // fold those into the moon control instead of generic chips
                val nm = svcName(svc, "Switch").trim().lowercase().replace(Regex("\\s+"), " ")
                if (svc.type == SVC.SWITCH && (nm.contains("moonlight") || nm == "mode night")) {
                    moonOn = chrValue(acc.aid, on).asBool()
                    moonOnTargets = tg(T.ON)
                    continue
                }
                if (svc.type == SVC.SWITCH && nm == "mode day") {
                    moonOffTargets = tg(T.ON)
                    continue
                }
                chips.add(ChipUi(cid(on), svcName(svc, "Switch"),
                    chrValue(acc.aid, on).asBool(), false, tg(T.ON)))
                continue
            }

            val tgl = on ?: active
            if (tgl != null && !mainToggleSet) {
                toggleTargets = tg(if (on != null) T.ON else T.ACTIVE)
                toggleIsActive = active != null && on == null
                mainToggleSet = true
            } else if (tgl != null && mainToggleSet && svc.type == SVC.LIGHT
                && svcName(svc, "") != acc.origName) {
                // a chip named like the accessory duplicates the card toggle — skip it
                chips.add(ChipUi(cid(tgl), svcName(svc, "Light"),
                    chrValue(acc.aid, tgl).asBool(), false, tg(T.ON)))
            }

            svc.ch(T.BRIGHT)?.let { c ->
                // Yeelight ceiling lights expose a second color/backlight ring
                // light that shares the accessory's name (recognized by its hue
                // char) — its slider just reads as a duplicate Brightness row on
                // the tile, so skip it; the main light's slider is the card-wide
                // dimmer and the moon pill covers the nightlight case
                if (hasMultipleLights && svc.ch(T.HUE) != null &&
                    svcName(svc, "") == acc.origName) return@let
                // multi-light accessories (main + moonlight): label sliders by service
                val label = svcName(svc, "Brightness")
                    .takeIf { hasMultipleLights && it != acc.origName } ?: "Brightness"
                controls.add(SliderCtl(cid(c), label, "%",
                    (c.minValue ?: 0.0).toFloat(), (c.maxValue ?: 100.0).toFloat(),
                    (c.minStep ?: 1.0).toFloat(),
                    (chrValue(acc.aid, c).asDouble() ?: 0.0).toFloat(), false, tg(T.BRIGHT)))
            }
            svc.ch(T.SPEED)?.let { c ->
                if (svc.type == SVC.HC) {
                    // this AC's hardware only has 3 real fan speeds; a 0-100
                    // slider misrepresents it as continuous. Until the first
                    // poll lands the value is unknown — no segment selected
                    val steps = listOf(33 to "Low", 66 to "Medium", 100 to "High")
                    val cur = chrValue(acc.aid, c).asDouble()?.roundToInt()
                    val nearest = cur?.let { cv -> steps.minByOrNull { abs(it.first - cv) }?.first }
                    controls.add(SegCtl(cid(c), steps, nearest, tg(T.SPEED)))
                } else {
                    // the purifier's fan is now driven entirely by the
                    // Auto/Turbo preset above, so it has no slider of its own
                    if (svc.type != SVC.AP) {
                        controls.add(SliderCtl(cid(c), "Speed", "%",
                            (c.minValue ?: 0.0).toFloat(), (c.maxValue ?: 100.0).toFloat(),
                            (c.minStep ?: 1.0).toFloat(),
                            (chrValue(acc.aid, c).asDouble() ?: 0.0).toFloat(), false, tg(T.SPEED)))
                    }
                }
            }
            svc.ch(T.CT)?.let { c ->
                controls.add(SliderCtl(cid(c), "Warmth", "",
                    (c.minValue ?: 140.0).toFloat(), (c.maxValue ?: 500.0).toFloat(),
                    (c.minStep ?: 1.0).toFloat(),
                    (chrValue(acc.aid, c).asDouble() ?: 0.0).toFloat(), true, tg(T.CT)))
            }
            svc.ch(T.TGT_POS)?.let { c ->
                controls.add(CurtainCtl(cid(c),
                    (chrValue(acc.aid, c).asDouble() ?: 0.0).toFloat(), tg(T.TGT_POS)))
            }

            val hcMode = svc.ch(T.TGT_HC)?.let { chrValue(acc.aid, it).asDouble()?.toInt() }
            svc.ch(T.TGT_HC)?.let { c ->
                // mode changes rarely (seasonal) — kept out of the everyday
                // card body and surfaced instead as a tap on the header text
                val labels = listOf(0 to "Auto", 1 to "Heat", 2 to "Cool")
                val valid = c.validValues ?: labels.map { it.first }
                modeCtl = SegCtl(cid(c), labels.filter { it.first in valid }, hcMode, tg(T.TGT_HC))
            }
            svc.ch(T.TGT_AP)?.let { c ->
                // Two useful states in practice: leave it alone, or run it hard.
                // "Turbo" is manual mode plus full fan, written together, which
                // is why the speed slider that used to sit under this is gone.
                val labels = listOf(1 to "Auto", 0 to "Turbo")
                val valid = c.validValues ?: labels.map { it.first }
                controls.add(SegCtl(
                    cid(c), labels.filter { it.first in valid },
                    chrValue(acc.aid, c).asDouble()?.toInt(), tg(T.TGT_AP),
                    alsoTargets = tg(T.SPEED),
                    alsoValues = mapOf(0 to 100),
                ))
            }

            // only show the setpoint that matters for the current mode (0=auto,1=heat,2=cool)
            if (hcMode != 1) svc.ch(T.COOL_TH)?.let { c ->
                controls.add(StepCtl(cid(c), "Cool to", chrValue(acc.aid, c).asDouble() ?: 0.0,
                    c.minValue ?: 10.0, c.maxValue ?: 35.0, stepOf(c), tg(T.COOL_TH)))
            }
            if (hcMode != 2) svc.ch(T.HEAT_TH)?.let { c ->
                controls.add(StepCtl(cid(c), "Heat to", chrValue(acc.aid, c).asDouble() ?: 0.0,
                    c.minValue ?: 0.0, c.maxValue ?: 25.0, stepOf(c), tg(T.HEAT_TH)))
            }
            svc.ch(T.TGT_TEMP)?.let { c ->
                controls.add(StepCtl(cid(c), "Target", chrValue(acc.aid, c).asDouble() ?: 0.0,
                    c.minValue ?: 10.0, c.maxValue ?: 38.0, stepOf(c), tg(T.TGT_TEMP)))
            }

            svc.ch(T.SWING)?.let { c ->
                chips.add(ChipUi(cid(c), "Swing", chrValue(acc.aid, c).asBool(), true, tg(T.SWING)))
            }

            // a sensor service that reports StatusActive false is talking about
            // a device it can't reach — every reading it returns is a filler
            // zero, so surface "—" rather than a plausible-looking number
            val live = svc.ch(T.STATUS_ACTIVE)
                ?.let { chrValue(acc.aid, it).asBool() } ?: true
            if (svc.ch(T.STATUS_ACTIVE) != null) {
                anyStatusActive = true
                if (live) allStatusInactive = false
            }
            fun reading(kind: SensorKind, value: String, unit: String) =
                sensors.add(SensorUi(kind, if (live) value else "—", unit, live))

            svc.ch(T.CUR_TEMP)?.let { c ->
                reading(SensorKind.TEMP, fmtNum(chrValue(acc.aid, c)), "°C")
            }
            svc.ch(T.HUMID)?.let { c ->
                reading(SensorKind.HUMIDITY, fmtNum(chrValue(acc.aid, c)), "%")
            }
            svc.ch(T.AIRQ)?.let { c ->
                val v = chrValue(acc.aid, c).asDouble()?.toInt() ?: 0
                reading(SensorKind.AIR_QUALITY, AIRQ_LABELS.getOrElse(v) { "—" }, "")
            }
            svc.ch(T.PM25)?.let { c ->
                reading(SensorKind.PM25, fmtNum(chrValue(acc.aid, c)), "µg/m³")
            }
            svc.ch(T.OCC)?.let { c ->
                reading(SensorKind.OCCUPANCY,
                    if (chrValue(acc.aid, c).asBool()) "Active" else "Idle", "")
            }
            svc.ch(T.MOTION)?.let { c ->
                reading(SensorKind.MOTION,
                    if (chrValue(acc.aid, c).asBool()) "Active" else "Idle", "")
            }
            svc.ch(T.FILTER)?.let { c ->
                reading(SensorKind.FILTER, fmtNum(chrValue(acc.aid, c)), "% filter")
            }
        }

        // on-state and subtitle from live (override-merged) values across all members
        for (m in members) {
            for (svc in m.services) {
                if (svc.type == SVC.INFO) continue
                for (c in svc.chars) {
                    val v = chrValue(m.aid, c)
                    if ((c.type == T.ON || c.type == T.ACTIVE) && v.asBool()) onAny = true
                    if (m === members[0]) {
                        when (c.type) {
                            T.CUR_TEMP -> v.asDouble()?.let { subParts.add("${fmtNum(it)}°C") }
                            T.CUR_HC -> v.asDouble()?.toInt()?.let { s ->
                                listOf("Off", "Idle", "Heating", "Cooling").getOrNull(s)
                                    ?.let { if (s >= 2) subParts.add(it) }
                            }
                            T.CUR_AP -> if (v.asDouble()?.toInt() == 2) subParts.add("Purifying")
                            T.BRIGHT -> v.asDouble()?.takeIf { it > 0 }
                                ?.let { subParts.add("${it.roundToInt()}%") }
                        }
                    }
                }
            }
        }
        // a fresh head-tap wins over polled state until the server catches up
        (overrides["main:$key"]?.first as? Boolean)?.let { onAny = it }

        val kind = tileKind(acc)
        val notReporting = anyStatusActive && allStatusInactive
        if (kind == TileKind.PURIFIER) {
            // keep the wall view simple: auto/manual + speed on the controls
            // tile, PM2.5 + the device's own air-quality band on the split-off
            // Air Quality tile (dropping the band left that tile showing a bare
            // number under a heading promising exactly that reading)
            chips.clear()
            sensors.retainAll {
                it.kind == SensorKind.PM25 || it.kind == SensorKind.AIR_QUALITY
            }
        }
        if (kind == TileKind.AC) {
            // the header's "inside" pill already shows this same reading —
            // a second copy on the tile is noise
            sensors.removeAll { it.kind == SensorKind.TEMP }
        }

        // lights: the main brightness leaves the control list — the whole
        // card becomes the dimmer (drag across it); extra sliders (e.g. a
        // moonlight brightness on multi-light accessories) stay as rows
        var dimmer: SliderCtl? = null
        if (kind == TileKind.LIGHT) {
            dimmer = controls.filterIsInstance<SliderCtl>().firstOrNull { !it.warm }
            dimmer?.let { controls.remove(it) }
        }

        val hasToggle = toggleTargets.isNotEmpty()
        val parts = subParts.take(3).joinToString(" · ")
        val sub = when {
            // an unreachable device reports "off, zero, manual" — saying so
            // would be a lie the tile has the information to avoid
            notReporting -> "Offline"
            hasToggle -> if (onAny) parts.ifEmpty { "On" } else "Off"
            kind == TileKind.SENSOR -> "" // the tile body shows the readings large
            // a covering states its position in the head, the way the Shelly
            // roller always has. Its control drops the caption on a short or
            // narrow tile, and without this the position had nowhere left to
            // show — only the fabric's position hinted at it
            kind == TileKind.CURTAIN -> controls.filterIsInstance<CurtainCtl>()
                .firstOrNull()
                ?.let { c ->
                    val open = c.value.roundToInt()
                    if (open <= 1) "Closed" else "$open% open"
                } ?: parts
            else -> parts
        }

        return TileUi(
            key = key,
            name = name,
            sub = sub,
            kind = kind,
            isOn = onAny && hasToggle,
            canToggle = hasToggle,
            hidden = key in serverSettings.hidden,
            isGroup = isGroup,
            origNames = members.map { it.origName },
            controls = controls,
            chips = chips,
            // accessories often expose the same reading through several services
            sensors = sensors.distinctBy { it.kind },
            shelly = null,
            toggleTargets = toggleTargets,
            toggleIsActive = toggleIsActive,
            notReporting = notReporting,
            modeControl = modeCtl,
            dimmer = dimmer,
            moon = if (moonOnTargets.isNotEmpty()) MoonUi(moonOn, moonOnTargets, moonOffTargets) else null,
        )
    }

    private fun stepOf(c: Chr): Double =
        c.minStep?.takeIf { it >= 0.5 } ?: 1.0

    private fun fmtNum(v: Any?): String {
        val d = v.asDouble() ?: return "—"
        val r = (d * 10).roundToInt() / 10.0
        return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
    }
}
