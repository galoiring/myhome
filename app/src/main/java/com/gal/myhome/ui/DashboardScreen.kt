package com.gal.myhome.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Curtains
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material.icons.rounded.Countertops
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gal.myhome.ChipUi
import com.gal.myhome.Control
import com.gal.myhome.CurtainCtl
import com.gal.myhome.DashboardViewModel
import com.gal.myhome.SegCtl
import com.gal.myhome.SensorKind
import com.gal.myhome.SensorUi
import com.gal.myhome.SliderCtl
import com.gal.myhome.StepCtl
import com.gal.myhome.TileKind
import com.gal.myhome.TileUi
import com.gal.myhome.R
import com.gal.myhome.UpdateState
import com.gal.myhome.YlRef
import com.gal.myhome.data.CameraCfg
import com.gal.myhome.data.Charging
import com.gal.myhome.data.FreeCharging
import com.gal.myhome.data.Health
import com.gal.myhome.data.ClockFormat
import com.gal.myhome.data.HourForecast
import com.gal.myhome.data.Room
import com.gal.myhome.data.TileHeight
import com.gal.myhome.data.TileWidth
import com.gal.myhome.data.Tesla
import com.gal.myhome.data.Weather
import com.gal.myhome.data.wmoInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/* signature "on" tints, independent of the dynamic palette so a lit tile
   always reads at a glance: warm amber for lights, cool blue for climate */
private class TintSet(
    val tileLight: Color, val tileDark: Color,
    val contentLight: Color, val contentDark: Color,
    val iconCircle: Color, val iconTint: Color,
)

private val AmberTint = TintSet(
    tileLight = Color(0xFFFFF2CC), tileDark = Color(0xFF4A3A12),
    contentLight = Color(0xFF4A3A00), contentDark = Color(0xFFFFE9A8),
    iconCircle = Color(0xFFFFCF47), iconTint = Color(0xFF4A3A00),
)

private val CoolTint = TintSet(
    tileLight = Color(0xFFD8E9FF), tileDark = Color(0xFF16324A),
    contentLight = Color(0xFF0A3355), contentDark = Color(0xFFBBD9FF),
    iconCircle = Color(0xFF7FB5FF), iconTint = Color(0xFF0A2A47),
)

private val PurpleTint = TintSet(
    tileLight = Color(0xFFEADDFF), tileDark = Color(0xFF3A2E55),
    contentLight = Color(0xFF3A2570), contentDark = Color(0xFFE3D9FF),
    iconCircle = Color(0xFFB79CFF), iconTint = Color(0xFF2E1F52),
)

private val TealTint = TintSet(
    tileLight = Color(0xFFDDF1EA), tileDark = Color(0xFF17332C),
    contentLight = Color(0xFF0E3B31), contentDark = Color(0xFFBFE5D9),
    iconCircle = Color(0xFF7ED4BC), iconTint = Color(0xFF0B3A2E),
)

private fun tintFor(kind: TileKind): TintSet = when (kind) {
    TileKind.AC, TileKind.PURIFIER, TileKind.FAN -> CoolTint
    TileKind.CURTAIN -> PurpleTint
    TileKind.SENSOR -> TealTint
    else -> AmberTint
}

// curtains and sensors have no on/off state (position- and reading-based),
// so unlike lights/climate their tint isn't conditional on tile.isOn —
// they always read as their own kind instead of looking like "off" tiles
private fun alwaysTinted(kind: TileKind): Boolean =
    kind == TileKind.CURTAIN || kind == TileKind.SENSOR

// A room full of identical lightbulbs is hard to read at a glance, and the
// kitchen and dining lights sit side by side. Where the tile's own name says
// what it is, use that instead of the generic kind icon. Deliberately a short
// list: a wrong guess is worse than a plain bulb.
fun tileIcon(kind: TileKind, name: String = ""): ImageVector {
    if (kind == TileKind.LIGHT || kind == TileKind.OUTLET || kind == TileKind.SWITCH) {
        val n = name.lowercase()
        when {
            "kitchen" in n -> return Icons.Rounded.Countertops
            "dining" in n -> return Icons.Rounded.TableRestaurant
        }
    }
    return tileKindIcon(kind)
}

private fun tileKindIcon(kind: TileKind): ImageVector = when (kind) {
    TileKind.LIGHT -> Icons.Rounded.Lightbulb
    TileKind.AC -> Icons.Rounded.AcUnit
    TileKind.PURIFIER -> Icons.Rounded.Air
    TileKind.FAN -> Icons.Rounded.Cyclone
    TileKind.OUTLET -> Icons.Rounded.Power
    TileKind.SWITCH -> Icons.Rounded.ToggleOn
    TileKind.SENSOR -> Icons.Rounded.Thermostat
    TileKind.CURTAIN -> Icons.Rounded.Curtains
    TileKind.CAMERA -> Icons.Rounded.Videocam
    TileKind.OTHER -> Icons.Rounded.Widgets
}

private fun sensorIcon(kind: SensorKind): ImageVector = when (kind) {
    SensorKind.TEMP -> Icons.Rounded.Thermostat
    SensorKind.HUMIDITY -> Icons.Rounded.WaterDrop
    SensorKind.AIR_QUALITY -> Icons.Rounded.Eco
    SensorKind.PM25 -> Icons.Rounded.BlurOn
    SensorKind.OCCUPANCY -> Icons.Rounded.Timer
    SensorKind.MOTION -> Icons.AutoMirrored.Rounded.DirectionsWalk
    SensorKind.FILTER -> Icons.Rounded.FilterAlt
}

private fun trimNum(d: Double): String {
    val r = (d * 10).roundToInt() / 10.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

/* ---------- clock ---------- */

@Composable
private fun rememberNow(): Date {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(10_000)
        }
    }
    return now
}

/* ---------- screen ---------- */

@Composable
fun DashboardScreen(vm: DashboardViewModel, onOpenSettings: () -> Unit) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val ui = vm.ui
    val now = rememberNow()

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp)
    ) {
        HeaderRow(
            vm = vm,
            now = now,
            showWeather = prefs.showWeather,
            showClock = prefs.showClock,
            clockFormat = prefs.clockFormat,
            onOpenSettings = onOpenSettings,
        )

        val tiles = ui.tiles.filter { !it.hidden }
        var liveCam by remember { mutableStateOf<CameraCfg?>(null) }
        // tile + its on-screen bounds, so the history popup can grow out of it
        var historyTile by remember { mutableStateOf<Pair<TileUi, Rect?>?>(null) }

        // doorbell press (relayed by the server) pops the live view once per
        // ring; closing it early doesn't reopen for the same press
        val doorbellCam = prefs.cameras.firstOrNull { it.doorbell }
        var handledRing by remember { mutableStateOf(0L) }
        LaunchedEffect(ui.ringAt) {
            if (doorbellCam != null && ui.ringAt > handledRing &&
                System.currentTimeMillis() - ui.ringAt < 45_000L
            ) {
                handledRing = ui.ringAt
                liveCam = doorbellCam
            }
        }
        when {
            !ui.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            tiles.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (ui.offline) "Can't reach the dashboard server" else "No devices",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp)
            ) {
                // landscape only: the climate block needs the width. Portrait
                // keeps the readings in the scrolling grid.
                val landscape = maxWidth > maxHeight
                val climate = if (landscape) tiles.filter(::isClimateTile).sortedWith(
                    compareBy(
                        { if (climateHasTemp(it)) 0 else 1 },
                        { it.room?.priority ?: 5 },
                        { it.name.lowercase() },
                    )
                ) else emptyList()
                // the doorbell shares the band: it's the one tile that wants
                // to be tall (it's a picture), and taking it out of the room
                // rows leaves them balanced enough to stretch the full width
                // instead of sitting centered between gutters
                val feature = if (climate.isEmpty()) null
                else tiles.firstOrNull { it.camera?.doorbell == true }
                val rest = tiles.filterNot {
                    (climate.isNotEmpty() && isClimateTile(it)) || it === feature
                }
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (climate.isNotEmpty()) {
                        // just under an even third. A climate card is a line
                        // of text and stops improving above ~90dp, while the
                        // grid rows below hold stacked Half tiles that are
                        // still hungry at 100 — so the rounding goes to them
                        ClimateStrip(
                            tiles = climate,
                            feature = feature,
                            vm = vm,
                            onOpenCamera = { liveCam = it },
                            onOpenHistory = { tile, bounds -> historyTile = tile to bounds },
                            modifier = Modifier.fillMaxWidth().weight(0.85f),
                        )
                    }
                    // a home that is nothing but sensors would leave the grid
                    // with no rows at all, and its row packer divides by them
                    if (rest.isNotEmpty()) {
                        RoomGroupedGrid(
                            tiles = rest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (climate.isEmpty()) 1f else 2.15f),
                        ) { t ->
                            TileCard(
                                t, vm,
                                onOpenCamera = { liveCam = it },
                                onOpenHistory = { tile, bounds -> historyTile = tile to bounds },
                            )
                        }
                    }
                }
            }
        }
        liveCam?.let { cam ->
            // doorbell cams are WebRTC (unplayable by the RTSP player) — show
            // server-rendered snapshots; other cams keep the live RTSP view
            if (cam.doorbell) {
                CameraSnapshotView(cam.name, cam.url, vm, onClose = { liveCam = null })
            } else {
                CameraLiveView(name = cam.name, url = cam.url, onClose = { liveCam = null })
            }
        }
        historyTile?.let { (t, bounds) ->
            HistorySheet(t, vm, origin = bounds, onClose = { historyTile = null })
        }
    }
}

@Composable
private fun HeaderRow(
    vm: DashboardViewModel,
    now: Date,
    showWeather: Boolean,
    showClock: Boolean,
    clockFormat: ClockFormat,
    onOpenSettings: () -> Unit,
) {
    val ui = vm.ui
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }
    val is24 = when (clockFormat) {
        ClockFormat.SYSTEM -> android.text.format.DateFormat.is24HourFormat(context)
        ClockFormat.H12 -> false
        ClockFormat.H24 -> true
    }
    val timeFmt = remember(is24) {
        SimpleDateFormat(if (is24) "HH:mm" else "h:mm a", Locale.getDefault())
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column {
            if (showClock) {
                Text(
                    timeFmt.format(now),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                dateFmt.format(now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (showWeather) WeatherStrip(ui.weather, ui.powerW, ui.tesla)
        }
        ui.charging?.let { ChargingChip(it) }
        ui.health?.let { HealthChip(it) }
        if (ui.offline) {
            Text(
                "offline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
        Box {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    Icons.Rounded.Settings, contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (vm.updateState is UpdateState.Available) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
            }
        }
    }
}

@Composable
private fun WeatherStrip(w: Weather?, power: Double? = null, tesla: Tesla? = null) {
    BoxWithConstraints {
    // Every child here is intrinsically sized, and the parent centres this row.
    // So when the row outgrows the header it does NOT simply push the last chip
    // off the end — it overflows symmetrically and clips the weather off the
    // LEFT edge, which is exactly what adding the Tesla chip did. Budget the
    // width instead, and give up hour cells first: the forecast is the only
    // part with a sensible "show fewer" answer, and the current conditions are
    // the thing you actually walk past and read.
    val gap = 14.dp
    val hourCell = 30.dp + 13.dp
    val fixed = 34.dp + 60.dp + 190.dp + gap * 3 +          // icon, temp, label column
        (if (power != null && power >= 1) 92.dp + gap else 0.dp) +
        (if (tesla != null) 250.dp + gap else 0.dp)   // double-size block
    val hourRoom = maxWidth - fixed - (1.dp + gap)          // minus the divider
    val hourCount = if (w == null) 0
    else (hourRoom / hourCell).toInt().coerceIn(0, w.hours.size)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (w != null) {
            val (icon, label) = wmoInfo(w.code)
            Text(icon, fontSize = 30.sp)
            Text(
                "${w.temp.roundToInt()}°",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
            )
            Column {
                Text(
                    "$label · feels like ${w.feels.roundToInt()}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WeatherStat(Icons.Rounded.ArrowUpward, "${w.hi.roundToInt()}°")
                    WeatherStat(Icons.Rounded.ArrowDownward, "${w.lo.roundToInt()}°")
                    WeatherStat(Icons.Rounded.WaterDrop, "${w.humidity}%")
                    // rain chance beats wind speed for "do I close the windows"
                    w.rainToday?.let { WeatherStat(Icons.Rounded.Umbrella, "$it%") }
                }
            }
            if (hourCount > 0) {
                Box(
                    Modifier
                        .height(34.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    w.hours.take(hourCount).forEach { h -> HourCell(h) }
                }
            }
        }
        // (a single "inside" temperature used to sit here; every room now has
        // its own sensor tile, so one house-wide number was just a worse
        // version of information already on the wall)
        // live metered power from the Shelly devices
        if (power != null && power >= 1) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        Icons.Rounded.Bolt, null,
                        Modifier.size(18.dp),
                        tint = Color(0xFFF29900),
                    )
                    Text(
                        "${power.roundToInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        "W",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        tesla?.let { TeslaChip(it) }
    }
    }
}

// Model 3 charge, from TeslaMate on the dashboard host. A parked Tesla sleeps
// within minutes, so most of the time this is a last-known reading rather than
// a live one — say so (dimmed + age) instead of showing a stale number as
// though the car just reported it.
@Composable
private fun TeslaChip(t: Tesla) {
    // a Model 3 at half charge is a normal, fine state of affairs — amber from
    // 50 % down cried wolf on most of the car's life. Amber is "plan a charge"
    // (30 %), red is "charge it now" (15 %).
    val band = when {
        t.battery > 30 -> Color(0xFF34A853)
        t.battery > 15 -> Color(0xFFF29900)
        else -> Color(0xFFD93025)
    }
    // always full strength. A parked car is asleep nearly all the time and its
    // charge doesn't drift while it is, so neither the fade nor an age label
    // told you anything you'd act on — they just made a working chip look ill.
    val alpha = 1f
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Image, not Icon: this one keeps its own colours instead of being
            // flattened to a single tint. Height-constrained with the width
            // left to the 2.9:1 aspect so the car never squashes.
            Image(
                painterResource(R.drawable.ic_tesla_car_photo),
                contentDescription = "Tesla",
                modifier = Modifier.height(40.dp),
                alpha = alpha,
            )
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${t.battery}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = band.copy(alpha = alpha),
                        modifier = Modifier.alignByBaseline(),
                    )
                    Text(
                        "%",
                        style = MaterialTheme.typography.labelMedium,
                        color = subColor,
                        modifier = Modifier.alignByBaseline().padding(start = 2.dp),
                    )
                    // charging beats asleep: a plugged-in car is the thing you
                    // want to see at a glance on the way out of the door
                    if (t.charging || t.pluggedIn) {
                        Icon(
                            Icons.Rounded.Bolt, null,
                            Modifier.size(17.dp).padding(start = 3.dp),
                            tint = if (t.charging) Color(0xFF34A853) else subColor,
                        )
                    }
                }
                // cabin temperature, last reported
                t.insideTemp?.let {
                    Text(
                        "${trimNum(it)}° cabin",
                        style = MaterialTheme.typography.labelMedium,
                        color = subColor,
                    )
                }
            }
            Icon(
                painterResource(R.drawable.ic_tesla), null,
                Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha * 0.7f),
            )
        }
    }
}


private val StatusOk = Color(0xFF34A853)
private val StatusWarn = Color(0xFFF29900)
private val StatusBad = Color(0xFFD93025)

private fun statusColor(status: String) = when (status) {
    "ok" -> StatusOk
    "warn" -> StatusWarn
    else -> StatusBad
}

@Composable
private fun HeaderChip(
    icon: ImageVector,
    tint: Color,
    text: String,
    sub: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.padding(end = 10.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint)
            Column {
                Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                sub?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = StatusOk)
                }
            }
        }
    }
}

@Composable
private fun HealthChip(h: Health) {
    var open by remember { mutableStateOf(false) }
    val color = when {
        h.bad -> StatusBad
        h.problems > 0 -> StatusWarn
        else -> StatusOk
    }
    HeaderChip(Icons.Rounded.MonitorHeart, color, if (h.problems == 0) "OK" else "${h.problems}") {
        open = true
    }
    if (!open) return
    AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } },
        title = {
            Text(if (h.problems == 0) "All systems normal" else "${h.problems} need attention")
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // problems first: they're the reason anyone opened this
                h.items.sortedBy { mapOf("bad" to 0, "warn" to 1)[it.status] ?: 2 }.forEach { i ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.padding(top = 6.dp).size(9.dp).clip(CircleShape)
                                .background(statusColor(i.status))
                        )
                        Column {
                            Text(i.label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                i.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun ChargingChip(c: Charging) {
    var open by remember { mutableStateOf(false) }
    val key = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    val cur = c.months.firstOrNull { it.month == key }
    val savedTotal = c.free?.let { (it.kwh * it.price).roundToInt() } ?: 0
    // the chip's kWh is this month's, so its saving is too; the dialog has the total
    val savedMonth = ((cur?.kwhFree ?: 0.0) * (c.free?.price ?: 0.0)).roundToInt()
    HeaderChip(
        Icons.Rounded.EvStation, StatusOk, "${cur?.kwh?.roundToInt() ?: 0} kWh",
        sub = if (savedMonth > 0) "₪$savedMonth saved" else null,
    ) {
        open = true
    }
    if (!open) return
    val max = c.months.maxOfOrNull { it.kwh }?.coerceAtLeast(1.0) ?: 1.0
    AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } },
        title = { Text("Tesla charging") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "This month: ${cur?.kwh?.roundToInt() ?: 0} kWh · ${cur?.sessions ?: 0} sessions · ₪${cur?.cost?.roundToInt() ?: 0} recorded (Work)",
                    style = MaterialTheme.typography.bodyMedium,
                )
                c.free?.takeIf { savedTotal > 0 }?.let { ParentsSavings(it, cur?.kwhFree ?: 0.0) }
                Row(
                    Modifier.fillMaxWidth().height(100.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    c.months.forEach { m ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${m.kwh.roundToInt()}", style = MaterialTheme.typography.labelSmall)
                            Box(
                                Modifier.fillMaxWidth()
                                    .height((70 * m.kwh / max).coerceAtLeast(3.0).dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (m.month == key) StatusOk
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                            Text(m.month.takeLast(2), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                c.last?.let { l ->
                    val pct = if (l.fromPct != null && l.toPct != null) " · ${l.fromPct}% → ${l.toPct}%" else ""
                    Text(
                        "Last: ${l.startDate.take(10)} · ${l.kwh.roundToInt()} kWh$pct",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

// Free electricity, courtesy of the parents: what it came to, and what the same
// kWh would have cost at the tariff we otherwise pay.
@Composable
private fun ParentsSavings(f: FreeCharging, monthKwh: Double) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StatusOk.copy(alpha = .14f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Charged at the parents' 💚", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${f.kwh.roundToInt()} kWh · ${f.sessions} sessions since ${f.since}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "This month: ${monthKwh.roundToInt()} kWh · ₪${(monthKwh * f.price).roundToInt()} saved",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Compared with ₪${"%.2f".format(Locale.US, f.price)}/kWh at work",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "₪${(f.kwh * f.price).roundToInt()}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text("saved", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun WeatherStat(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HourCell(h: HourForecast) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "%02d".format(h.hour),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(wmoInfo(h.code).first, fontSize = 15.sp)
        Text(
            "${h.temp.roundToInt()}°",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
        )
        if (h.rain >= 20) {
            Text(
                "${h.rain}%",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF4A9BD9),
            )
        }
    }
}

/* ---------- climate strip ---------- */

// The room readings are what you walk past and read, and they were the LAST
// thing on the panel: below every control, sharing a row with the doorbell,
// under a row label naming three rooms at once, and squeezed into whatever
// height the row packer had left (which is what clipped the hero numbers).
// They get their own strip under the header instead — one card per room,
// same place and same size every time, independent of how many devices a
// room happens to own.
private fun isClimateTile(t: TileUi): Boolean =
    t.kind == TileKind.SENSOR && t.controls.isEmpty() && t.sensors.isNotEmpty()

private fun climateHasTemp(t: TileUi): Boolean =
    t.sensors.any { it.kind == SensorKind.TEMP }

@Composable
private fun ClimateStrip(
    tiles: List<TileUi>,
    feature: TileUi?,
    vm: DashboardViewModel,
    onOpenCamera: (CameraCfg) -> Unit,
    onOpenHistory: (TileUi, Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // two columns of half-height cards rather than one row of tall ones:
        // a reading is a line of text, and a tall card just puts air around it
        Column(
            Modifier.weight(2.6f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            tiles.chunked(2).forEach { pair ->
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { t ->
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            ClimateCard(t, vm, onOpenHistory)
                        }
                    }
                    // an odd count (three rooms reporting, say) used to leave
                    // a card-shaped hole next to the last one — let it span
                }
            }
        }
        if (feature != null) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                TileCard(feature, vm, onOpenCamera = onOpenCamera, onOpenHistory = onOpenHistory)
            }
        }
    }
}

/* One reading, sized for reading across a room: name and humidity on top,
   the number and its comfort band on the floor, 24h trend behind. Tapping
   opens the same history sheet the old sensor tile did. */
@Composable
private fun ClimateCard(
    tile: TileUi,
    vm: DashboardViewModel,
    onOpenHistory: (TileUi, Rect?) -> Unit,
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tint = TealTint
    val bg = (if (dark) tint.tileDark else tint.tileLight).copy(alpha = if (dark) 0.90f else 0.86f)
    val onContent = if (dark) tint.contentDark else tint.contentLight
    val subColor = onContent.copy(alpha = if (dark) .82f else .92f)
    val sheenBrush = remember(dark) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.07f else 0.40f),
            0.28f to Color.Transparent,
        )
    }

    val temp = tile.sensors.firstOrNull { it.kind == SensorKind.TEMP }
    val humidity = tile.sensors.firstOrNull { it.kind == SensorKind.HUMIDITY }
    val pm25 = tile.sensors.firstOrNull { it.kind == SensorKind.PM25 }
    val airq = tile.sensors.firstOrNull { it.kind == SensorKind.AIR_QUALITY }
    // the device's own air-quality band beats one derived from PM2.5 — the
    // purifier measures more than particulates
    val band: Pair<String, Color>? = when {
        tile.notReporting -> "No data" to OfflineGray
        temp != null -> temp.value.toDoubleOrNull()
            ?.let { tempStatus(it, prefs.comfortTempLow, prefs.comfortTempHigh) }
        else -> airq?.value?.takeIf { it != "—" }?.let { it to airQualityPillColor(it) }
            ?: pm25?.value?.toDoubleOrNull()?.let { pm25Status(it) }
    }
    val suffix = if (temp != null) "temp" else if (pm25 != null) "pm25" else null
    val series = suffix?.let { sfx -> tile.origNames.firstNotNullOfOrNull { vm.histories["$it|$sfx"] } }
    val dayAgo = System.currentTimeMillis() - 24 * 3600 * 1000L
    val pts = series?.filter { it.first >= dayAgo }.orEmpty()

    var bounds by remember { mutableStateOf<Rect?>(null) }
    Surface(
        onClick = {
            if (prefs.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onOpenHistory(tile, bounds)
        },
        shape = RoundedCornerShape(24.dp),
        color = bg,
        border = BorderStroke(1.dp, onContent.copy(alpha = .15f)),
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { bounds = it.boundsInWindow() },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (pts.size >= 2) {
                Sparkline(
                    pts,
                    color = (band?.second ?: onContent).copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(maxHeight * 0.42f),
                )
            }
            Box(Modifier.fillMaxSize().background(sheenBrush))
            // the card is wide and short, so the hero is only limited by the
            // height — step it down rather than let it clip on a small panel
            val heroStyle = when {
                maxHeight >= 88.dp -> MaterialTheme.typography.displayMedium
                maxHeight >= 74.dp -> MaterialTheme.typography.displaySmall
                else -> MaterialTheme.typography.headlineMedium
            }
            Row(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (temp != null) Icons.Rounded.Thermostat else Icons.Rounded.BlurOn,
                            null,
                            Modifier.size(18.dp),
                            tint = band?.second ?: subColor,
                        )
                        Text(
                            tile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = onContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    band?.let { (label, color) ->
                        StatusPill(label, color, Modifier.padding(top = 7.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val hero = temp?.let { "${it.value}°" } ?: pm25?.value ?: "—"
                    Text(
                        hero,
                        style = heroStyle,
                        fontWeight = FontWeight.Medium,
                        // neutral while comfy; the number itself turns
                        // amber/red when the room drifts out of band
                        color = band?.second?.takeIf { temp != null && it != BandGreen } ?: onContent,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (temp == null && pm25 != null) {
                        Text(
                            pm25.unit,
                            style = MaterialTheme.typography.titleSmall,
                            color = subColor,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    humidity?.let {
                        Box(Modifier.padding(start = 12.dp)) {
                            HumidityPill(it, subColor, onContent)
                        }
                    }
                }
            }
        }
    }
}

/* ---------- room-grouped, no-scroll grid ---------- */

// bigSingleRoom: a room with 3+ tiles that owns its row — its packing stays
// as-authored (no vertical pairing of full tiles), unlike merged small-room
// rows where lone tiles are allowed to stack two-high to fill the space
private class RoomRow(val label: String?, val tiles: List<TileUi>, val bigSingleRoom: Boolean = false)

// consecutive same-room runs (the tile list is already room-priority sorted);
// small rooms (<=2 tiles) are merged onto a shared row instead of getting a
// near-empty row of their own — e.g. Bedroom's single light shares a row
// with Baby Room rather than each claiming a full-width row.
private fun groupIntoRows(tiles: List<TileUi>): List<RoomRow> {
    data class Run(val room: Room?, val items: List<TileUi>)
    val runs = mutableListOf<Run>()
    var i = 0
    while (i < tiles.size) {
        val room = tiles[i].room
        var j = i
        while (j < tiles.size && tiles[j].room == room) j++
        runs.add(Run(room, tiles.subList(i, j)))
        i = j
    }

    val rows = mutableListOf<RoomRow>()
    var bufTiles = mutableListOf<TileUi>()
    var bufRooms = mutableListOf<Room>()
    var bufHasUnlabeled = false
    fun flush() {
        if (bufTiles.isNotEmpty()) {
            val label = if (bufRooms.isEmpty()) null
            else bufRooms.distinct().joinToString(" · ") { it.label }
            rows.add(RoomRow(label, bufTiles))
            bufTiles = mutableListOf()
            bufRooms = mutableListOf()
            bufHasUnlabeled = false
        }
    }
    for (run in runs) {
        val labelableRoom = run.room?.takeIf { it != Room.OTHER }
        when {
            run.items.size >= 3 -> {
                flush()
                rows.add(RoomRow(labelableRoom?.label, run.items, bigSingleRoom = true))
            }
            // unassigned devices never share a row with a named room, so a
            // curated room's row stays exactly that room (or merged rooms)
            labelableRoom == null -> {
                flush()
                bufTiles.addAll(run.items)
                bufHasUnlabeled = true
            }
            else -> {
                if (bufHasUnlabeled) flush()
                bufTiles.addAll(run.items)
                bufRooms.add(labelableRoom)
            }
        }
    }
    flush()
    return rows
}

// a column is one Normal-height tile, or two Half-height tiles of the same
// width stacked together. Half is a request to SHARE a column, so a lone
// Half tile (no matching neighbor) fills its column instead of rendering
// short over a dead half-cell — that empty cell was the most visible hole
// in the panel whenever a pairing didn't come off. Units are fractional: a
// tile's widthFactor applies fine ±% trims the coarse S/M/L system can't
private class PackedColumn(val units: Float, val tiles: List<TileUi>)

private fun adjUnits(t: TileUi): Float = t.width.units * t.widthFactor

// a full-height tile only shares a column if what it carries fits in half a
// row: a name, a reading and at most one control (a light's warmth row, a
// covering's window). A mode dropdown or a second control needs the height
private fun stacksWhenNormal(t: TileUi): Boolean =
    t.controls.size <= 1 && t.modeControl == null && t.chips.size <= 1

private fun packRow(tiles: List<TileUi>, allowNormalStack: Boolean = false): List<PackedColumn> {
    val cols = mutableListOf<PackedColumn>()
    var i = 0
    while (i < tiles.size) {
        val t = tiles[i]
        val next = tiles.getOrNull(i + 1)
        // pair two same-width tiles into one two-high column: always for
        // Half+Half, and — in merged small-room rows — also for Normal+Normal,
        // so two lone medium tiles (e.g. a bedroom + baby light) sit one above
        // the other instead of each stretching across a near-empty row
        // Widths no longer have to match. They used to, and the failure was
        // silent and baffling: a Large curtain next to a Small roller simply
        // refused to pair, so each "Half" tile filled a whole column at full
        // height and the row came out as slabs. The column takes the wider of
        // the two, which is what the sizes were asking for anyway.
        val bothHalf = t.height == TileHeight.HALF && next?.height == TileHeight.HALF
        // …but only tiles light enough to survive it. Stacking halves a tile's
        // height, and the AC (a mode dropdown, a fan row and a setpoint
        // stepper) simply doesn't fit in half a row — it rendered with its
        // stepper cut off by the tile floor
        val bothNormal = allowNormalStack &&
            t.height == TileHeight.NORMAL && next?.height == TileHeight.NORMAL &&
            stacksWhenNormal(t) && stacksWhenNormal(next)
        if (next != null && (bothHalf || (bothNormal && next.width == t.width))) {
            cols.add(PackedColumn(maxOf(adjUnits(t), adjUnits(next)), listOf(t, next)))
            i += 2
        } else {
            cols.add(PackedColumn(adjUnits(t), listOf(t)))
            i += 1
        }
    }
    return cols
}

@Composable
fun RoomGroupedGrid(
    tiles: List<TileUi>,
    modifier: Modifier = Modifier,
    tileContent: @Composable (TileUi) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val gap = 12.dp
        if (maxHeight > maxWidth) {
            // portrait fallback: normal scrolling grid, no room grouping
            LazyVerticalGrid(
                columns = GridCells.Adaptive(240.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(tiles.size) { i -> tileContent(tiles[i]) }
            }
            return@BoxWithConstraints
        }
        val rawRows = groupIntoRows(tiles)
        // coalesce a sparse trailing row (≤3 tiles) up into the row before it
        // when the combined PACKED width still fits — packing must be measured
        // on the merged row because stacking (Half pairs, merged-row Normal
        // pairs) frees width the raw tile sum can't see; two sparse centered
        // rows that stack into one full row should render as one row
        val maxRowUnits = 11f
        val rows = mutableListOf<RoomRow>()
        for (r in rawRows) {
            val prev = rows.lastOrNull()
            val mergedUnits = if (prev == null) Float.MAX_VALUE
            else packRow(prev.tiles + r.tiles, allowNormalStack = true)
                .map { it.units }.sum()
            if (prev != null && !prev.bigSingleRoom && r.tiles.size <= 3 &&
                mergedUnits <= maxRowUnits
            ) {
                val label = listOfNotNull(prev.label, r.label)
                    .flatMap { it.split(" · ") }.distinct().joinToString(" · ")
                    .ifEmpty { null }
                rows[rows.size - 1] = RoomRow(label, prev.tiles + r.tiles)
            } else {
                rows.add(r)
            }
        }
        val packedRows = rows.map { it.label to packRow(it.tiles, allowNormalStack = !it.bigSingleRoom) }
        // a shared baseline unit width, sized so the most-constrained row
        // exactly fills the available width. Gaps must be counted per UNIT
        // boundary (totalUnits - 1), not per column: a Medium tile's width is
        // defined as two units plus the gap between them, so dividing by
        // column gaps only made every multi-unit row overflow the right edge
        // by one gap per extra unit — clipping the rightmost tile's content
        val minUnitWidth = packedRows.minOf { (_, cols) ->
            val totalUnits = cols.map { it.units }.sum()
            (maxWidth - gap * (totalUnits - 1)) / totalUnits
        }
        // a sparse row may stretch a bit past the shared baseline (capped) so
        // it doesn't look like a mostly-empty row, but never all the way to
        // its own natural width — that's what made a 3-tile row look
        // oversized next to a 6-tile one before. Any width still left over
        // is centered rather than left trailing on one side. (Computed here,
        // outside ColumnScope below, since `maxWidth` needs the
        // BoxWithConstraints receiver.)
        val rowUnitWidths = packedRows.map { (_, cols) ->
            val totalUnits = cols.map { it.units }.sum()
            val naturalWidth = (maxWidth - gap * (totalUnits - 1)) / totalUnits
            minOf(naturalWidth, minUnitWidth * 1.3f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            packedRows.forEachIndexed { rowIndex, (label, cols) ->
                val rowUnitWidth = rowUnitWidths[rowIndex]
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    // a hand-ordered tile list can put the same room on two
                    // rows running; repeating its name says nothing and costs
                    // the row 22dp of tile height
                    val repeated = rowIndex > 0 && packedRows[rowIndex - 1].first == label
                    if (label != null && !repeated) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
                        )
                    }
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                    ) {
                        cols.forEach { col ->
                            val colWidth = rowUnitWidth * col.units + gap * (col.units - 1)
                            Box(Modifier.width(colWidth).fillMaxHeight()) {
                                if (col.tiles.size == 2) {
                                    Column(
                                        Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(gap),
                                    ) {
                                        Box(Modifier.weight(1f).fillMaxWidth()) { tileContent(col.tiles[0]) }
                                        Box(Modifier.weight(1f).fillMaxWidth()) { tileContent(col.tiles[1]) }
                                    }
                                } else {
                                    tileContent(col.tiles[0])
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------- tile ---------- */

@Composable
fun TileCard(
    tile: TileUi,
    vm: DashboardViewModel,
    onOpenCamera: (CameraCfg) -> Unit = {},
    onOpenHistory: (TileUi, Rect?) -> Unit = { _, _ -> },
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val tint = tintFor(tile.kind)
    val tinted = tile.isOn || alwaysTinted(tile.kind)
    val onTile = if (dark) tint.tileDark else tint.tileLight
    val onContent = if (dark) tint.contentDark else tint.contentLight
    // glass translucency — subtle enough that legibility from across the room
    // isn't hurt, just enough to let the ambient background blobs show through.
    // Light mode can afford a touch more now that the untinted fill stepped up
    // to surfaceContainerHigh: more of the ambient wash reads through the pane.
    val glassAlpha = if (dark) 0.90f else 0.86f
    val bg by animateColorAsState(
        (when {
            tinted -> onTile
            // an untinted tile in light mode sat a hair off white on a near-white
            // background, so "off" read as absent rather than off — the off
            // tiles were the hardest things on the panel to see. Dark mode
            // already has the separation, so only light needs the deeper step.
            dark -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }).copy(alpha = glassAlpha),
        label = "tileBg",
    )
    // hairline edge so the glass cards read as distinct panes instead of flat
    // fills: bright glass highlight on light, faint on dark, and a matching
    // warm/cool edge on tinted tiles — animated so on/off stays smooth
    val borderColor by animateColorAsState(
        when {
            tinted -> onContent.copy(alpha = .15f)
            dark -> Color.White.copy(alpha = .08f)
            // a white hairline on a near-white card is no edge at all; an
            // outline tone actually draws the pane
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = .7f)
        },
        label = "tileBorder",
    )
    // in light mode the selected segment used the tile's content colour, which
    // is near-black — it became the heaviest thing on the whole panel for what
    // is only a mode switch. The tile's own accent is just as unmistakable.
    val segAccent = if (dark) null else tint.iconCircle
    val nameColor = if (tinted) onContent else MaterialTheme.colorScheme.onSurface
    // sub-labels carry real information — "On · 13 W", "Purifying", "4% open"
    // — but sat at .75 alpha on a pale tint, which is under the contrast a wall
    // panel needs at two or three metres. Raised, and more so on light where
    // the tints are palest.
    val subColor = if (tinted) onContent.copy(alpha = if (dark) .82f else .92f)
    else if (dark) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.onSurface.copy(alpha = .72f)

    // sensor tiles open their 24h history instead of toggling
    val opensHistory = tile.kind == TileKind.SENSOR && !tile.canToggle
    val tappable = tile.canToggle || tile.camera != null || opensHistory
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && tappable) 0.97f else 1f,
        label = "tilePress",
    )
    val glowBrush = remember(tint, dark) {
        Brush.radialGradient(listOf(tint.iconCircle.copy(alpha = if (dark) 0.30f else 0.22f), Color.Transparent))
    }
    // top-edge highlight that makes the card read as glass rather than paint;
    // stronger on light, where there's no lit hairline to do the job
    val sheenBrush = remember(dark) {
        // falls off fast and high: a highlight on the top edge, not a wash over
        // the card. Anything slower lightens the background behind the title
        // and gives back the contrast the sub-label fix just won.
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.07f else 0.40f),
            0.28f to Color.Transparent,
        )
    }

    // where the card sits on screen — the history popup grows out of this rect
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    // doorbell taps grab a fresh frame shown inside the tile itself
    var peekTick by remember(tile.key) { mutableStateOf(0) }
    // the whole card is the on/off button — inner controls consume their own touches
    Surface(
        onClick = {
            if (prefs.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            when {
                tile.camera?.doorbell == true -> peekTick++
                tile.camera != null -> onOpenCamera(tile.camera)
                opensHistory -> onOpenHistory(tile, cardBounds)
                else -> vm.toggleTile(tile)
            }
        },
        enabled = tappable,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { cardBounds = it.boundsInWindow() }
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        if (tile.kind == TileKind.CAMERA && tile.camera?.doorbell == true) {
            DoorbellTileBody(tile, vm, nameColor, subColor, peekTick)
            return@Surface
        }
        if (tile.kind == TileKind.CAMERA) {
            Box(Modifier.fillMaxSize()) {
                tile.camera?.let { cfg -> CameraSnapshotBox(cfg.url, Modifier.fillMaxSize()) }
                Row(
                    Modifier.align(Alignment.TopStart).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(tileIcon(tile.kind, tile.name), null, Modifier.size(18.dp), tint = Color.White)
                    Text(
                        tile.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    tile.sub,
                    color = Color.White.copy(alpha = .75f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                )
            }
            return@Surface
        }

        // drag anywhere across a light tile to dim it — the fill tracks the
        // finger, tap still toggles; inner controls consume their own touches
        var dimDrag by remember(tile.key) { mutableStateOf<Float?>(null) }
        val dimmer = tile.dimmer
        val commitDim: (Float) -> Unit = { v ->
            if (prefs.hapticFeedback) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            // setting brightness on an off light also turns it on
            if (!tile.isOn) vm.toggleTile(tile)
            val moon = tile.moon
            if (moon != null && v <= MOON_EDGE) {
                // below the dimmest useful brightness is moonlight, not "very
                // dim" — the mode you actually want at 3am, reachable by the
                // gesture you're already making instead of a separate target
                if (!moon.on) vm.setMoon(tile, true)
            } else {
                if (moon?.on == true) vm.setMoon(tile, false)
                val yl = dimmer?.yl
                if (yl != null) vm.setYeelight(yl, v.roundToInt())
                else dimmer?.let { vm.sendChars(it.targets, v.roundToInt()) }
            }
        }
        // while dragging, the finger position decides; otherwise the light's
        // actual mode does
        val moonZone = tile.moon != null &&
            (dimDrag?.let { it <= MOON_EDGE } ?: (tile.moon?.on == true))
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .then(
                    if (dimmer == null) Modifier
                    else Modifier.pointerInput(tile.key) {
                        detectHorizontalDragGestures(
                            onDragStart = { off ->
                                dimDrag = (off.x / size.width * 100f).coerceIn(1f, 100f)
                            },
                            onHorizontalDrag = { change, _ ->
                                dimDrag = (change.position.x / size.width * 100f)
                                    .coerceIn(1f, 100f)
                            },
                            onDragEnd = {
                                dimDrag?.let(commitDim)
                                dimDrag = null
                            },
                            onDragCancel = { dimDrag = null },
                        )
                    }
                )
        ) {
        // the tile's real rendered height — a Half-configured tile with no
        // stacking partner renders full height, and a Normal one can end up
        // short in a stacked column, so config height can't gate content
        val tileMaxHeight = maxHeight
        val tileMaxWidth = maxWidth
        // brightness fill — the tile's level at a glance; soft trailing edge
        // so a mid-level fill doesn't slice a tall tile with a hard line
        if (dimmer != null) {
            val frac by animateFloatAsState(
                if (tile.isOn || dimDrag != null) {
                    ((dimDrag ?: dimmer.value) / 100f).coerceIn(0f, 1f)
                } else 0f,
                label = "dimFill",
            )
            if (frac > 0.01f || moonZone) {
                val fillColor = if (moonZone) MoonFill.copy(alpha = if (dark) 0.45f else 0.30f)
                else tint.iconCircle.copy(alpha = if (dark) 0.28f else 0.30f)
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(
                            Brush.horizontalGradient(
                                0f to fillColor, 0.82f to fillColor, 1f to Color.Transparent,
                            )
                        )
                )
            }
        }
        // soft glow wash for an active tile, clipped to the card's own rounded
        // shape by Surface — no RenderEffect/blur() needed, works on minSdk 26
        if (tinted) {
            Box(Modifier.fillMaxSize().background(glowBrush))
        }
        // specular sheen: the light catching the top of a pane of glass. Dark
        // mode gets this free from its white hairline border reading as a lit
        // edge; on light the same hairline is invisible, so the sheen has to be
        // drawn. Falls off by the middle of the card so it never touches text.
        Box(Modifier.fillMaxSize().background(sheenBrush))
        // a short sensor tile (Half height) has no room for the dedicated
        // trend slot the tall branch gets — anchor the 24h sparkline to the
        // tile floor instead, behind the hero reading
        if (tile.kind == TileKind.SENSOR && tile.controls.isEmpty() && tileMaxHeight < 190.dp) {
            val temp = tile.sensors.firstOrNull { it.kind == SensorKind.TEMP }
            val pm25 = tile.sensors.firstOrNull { it.kind == SensorKind.PM25 }
            val suffix = if (temp != null) "temp" else if (pm25 != null) "pm25" else null
            val series = suffix?.let { sfx ->
                tile.origNames.firstNotNullOfOrNull { vm.histories["$it|$sfx"] }
            }
            val dayAgo = System.currentTimeMillis() - 24 * 3600 * 1000L
            val pts = series?.filter { it.first >= dayAgo }.orEmpty()
            if (pts.size >= 2) {
                val trendColor = pm25?.value?.toDoubleOrNull()?.let { pm25Status(it).second }
                    ?: nameColor
                Sparkline(
                    pts,
                    color = trendColor.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(tileMaxHeight * 0.36f),
                )
            }
        }

        val hasBody =
            tile.controls.isNotEmpty() || tile.chips.isNotEmpty() || tile.sensors.isNotEmpty()
        // a stacked Half tile gets roughly half a row: ~100dp against a full
        // tile's ~220. Everything chrome — padding, the head's icon circle,
        // the gap above the controls — has to give way there, or the control
        // itself is what runs out of room (the curtain's window was clipping
        // down to nothing between the head and the tile floor)
        val compact = tileMaxHeight < 130.dp
        Column(
            Modifier.padding(
                horizontal = if (compact) 12.dp else 14.dp,
                vertical = if (compact) 8.dp else 12.dp,
            )
        ) {
            if (!hasBody) {
                // simple tile: center the head vertically, larger icon — but
                // the 64dp circle costs width a one-unit tile hasn't got, and
                // it was eating it out of the name ("Kitchen Light" came out
                // as "Kitc…")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    TileHead(
                        tile, nameColor, subColor,
                        big = tileMaxWidth >= 210.dp && tileMaxHeight >= 130.dp,
                        compact = compact,
                        narrow = tileMaxWidth < 210.dp,
                    )
                }
            } else if (tile.kind == TileKind.SENSOR && tile.controls.isEmpty()) {
                // room sensor: show the reading large, like a thermometer card
                val temp = tile.sensors.firstOrNull { it.kind == SensorKind.TEMP }
                val pm25 = tile.sensors.firstOrNull { it.kind == SensorKind.PM25 }
                val humidity = tile.sensors.firstOrNull { it.kind == SensorKind.HUMIDITY }
                val airq = tile.sensors.firstOrNull { it.kind == SensorKind.AIR_QUALITY }
                // the device's own air-quality band beats one derived from
                // PM2.5 — the purifier measures more than particulates
                val pmStatus = airq?.value?.takeIf { it != "—" }
                    ?.let { it to airQualityPillColor(it) }
                    ?: pm25?.value?.toDoubleOrNull()?.let { pm25Status(it) }
                val tempBand = temp?.value?.toDoubleOrNull()
                    ?.let { tempStatus(it, prefs.comfortTempLow, prefs.comfortTempHigh) }
                // status-colored icon circle: AQ tiles follow the PM2.5 band,
                // temp tiles the nursery comfort band
                val (accentCircle, accentIcon) = when {
                    pmStatus != null -> pmStatus.second to Color.White
                    tempBand != null -> tempBand.second to Color.White
                    else -> null to null
                }
                TileHead(
                    tile, nameColor, subColor, big = false,
                    accentCircle = accentCircle, accentIcon = accentIcon,
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // hero scale follows the tile's width
                    val heroStyle = when (tile.width) {
                        TileWidth.SMALL -> MaterialTheme.typography.displaySmall
                        TileWidth.MEDIUM -> MaterialTheme.typography.displayMedium
                        TileWidth.LARGE -> MaterialTheme.typography.displayLarge
                    }
                    // a short (stacked Half) tile has no vertical room for a
                    // pill row under the hero — stacking them pushed the pills
                    // onto the floor sparkline
                    val compact = tileMaxHeight < 190.dp
                    if (temp != null) {
                        val heroColor =
                            // neutral while comfy; the number itself turns
                            // amber/red when the room drifts out of band
                            tempBand?.second?.takeIf { it != BandGreen } ?: nameColor
                        if (compact) {
                            // humidity beside the hero; the band pill is
                            // dropped — the tinted circle + number carry it
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    "${temp.value}°",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = heroColor,
                                )
                                humidity?.let { HumidityPill(it, subColor, nameColor) }
                            }
                        } else {
                            Text(
                                "${temp.value}°",
                                style = heroStyle,
                                fontWeight = FontWeight.Medium,
                                color = heroColor,
                            )
                            Row(
                                Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (tile.notReporting) StatusPill("No data", OfflineGray)
                                else tempBand?.let { (label, color) -> StatusPill(label, color) }
                                humidity?.let { HumidityPill(it, subColor, nameColor) }
                            }
                        }
                    } else if (pm25 != null) {
                        Row {
                            Text(
                                pm25.value,
                                style = heroStyle,
                                fontWeight = FontWeight.Medium,
                                color = nameColor,
                                modifier = Modifier.alignByBaseline(),
                            )
                            Text(
                                pm25.unit,
                                style = MaterialTheme.typography.titleSmall,
                                color = subColor,
                                modifier = Modifier.alignByBaseline().padding(start = 5.dp),
                            )
                        }
                        if (!compact) {
                            if (tile.notReporting) {
                                StatusPill("No data", OfflineGray, Modifier.padding(top = 6.dp))
                            } else pmStatus?.let { (label, color) ->
                                StatusPill(label, color, Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                    val rest = tile.sensors.filterNot {
                        // the air-quality band is already the status pill above
                        it === temp || it === pm25 || it === airq ||
                            (temp != null && it === humidity)
                    }
                    if (rest.isNotEmpty()) {
                        Row(
                            Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rest.forEach { s ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(sensorIcon(s.kind), null, Modifier.size(16.dp), tint = subColor)
                                    Text(s.value, style = MaterialTheme.typography.titleMedium, color = nameColor)
                                    if (s.unit.isNotEmpty()) {
                                        Text(s.unit, style = MaterialTheme.typography.labelSmall, color = subColor)
                                    }
                                }
                            }
                        }
                    }
                    // 24h trend under the hero fills the tile's dead space —
                    // gated on the measured slot height (not the configured
                    // size), so it draws whenever there's actually room for it
                    if (tileMaxHeight >= 190.dp) {
                        val suffix = if (temp != null) "temp" else if (pm25 != null) "pm25" else null
                        val series = suffix?.let { sfx ->
                            tile.origNames.firstNotNullOfOrNull { vm.histories["$it|$sfx"] }
                        }
                        val dayAgo = System.currentTimeMillis() - 24 * 3600 * 1000L
                        val pts = series?.filter { it.first >= dayAgo }.orEmpty()
                        if (pts.size >= 2) {
                            Sparkline(
                                pts,
                                color = pmStatus?.second ?: nameColor.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .height(34.dp),
                            )
                        }
                    }
                }
            } else {
                // a Half light tile can't stack head + warmth row + brightness
                // bar: the warmth row is what gets squeezed to nothing. It
                // rides in the head instead, where there's width going spare
                val warmth = (tile.controls.singleOrNull() as? SliderCtl)?.takeIf { it.warm }
                val warmthInHead = compact && warmth != null && tile.dimmer != null
                TileHead(
                    tile, nameColor, subColor, big = false,
                    modeControl = tile.modeControl,
                    onSelectMode = { v -> tile.modeControl?.let { vm.sendChars(it.targets, v) } },
                    compact = compact,
                    narrow = tileMaxWidth < 210.dp,
                    trailing = if (!warmthInHead) null else ({
                        WarmthDots(warmth!!, vm, nameColor, subColor, tile, compact = true)
                    }),
                )
                val soloStepper = tile.controls.count { it is StepCtl } == 1
                val dimControls = tile.canToggle && !tile.isOn
                // a handful of simple controls (Curtain's one visual, the
                // purifier's speed+mode, the AC's fan+setpoint, a light's
                // warmth row) get equal-share weighted heights so they fill
                // the tile exactly — no dead space and no scrolling in Half
                // height — with sensors and a chip or two on natural-height
                // bottom rows. Richer tiles keep the scrollable fallback
                val flexible = tile.controls.size <= 3 && tile.chips.size <= 2
                if (warmthInHead) {
                    // the head is carrying it; leave the rest of the tile to
                    // the brightness bar
                    Spacer(Modifier.weight(1f))
                } else if (flexible) {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = if (compact) 6.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp),
                    ) {
                        tile.controls.forEach { ctl ->
                            Box(
                                Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                ControlView(ctl, vm, nameColor, subColor, soloStepper, dimControls,
                                    moonTile = tile, accent = segAccent, compact = compact,
                                    // a control gives up its own labels sooner
                                    // than the head does: a one-unit tile is
                                    // all window and no room for captions
                                    narrow = tileMaxWidth < 300.dp)
                            }
                        }
                        if (tile.sensors.isNotEmpty()) SensorsRow(tile.sensors, nameColor, subColor)
                        if (tile.chips.isNotEmpty()) ChipsRow(tile.chips, vm)
                    }
                } else {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        tile.controls.forEach {
                            ControlView(it, vm, nameColor, subColor, soloStepper, dimControls,
                                moonTile = tile, accent = segAccent)
                        }
                        if (tile.sensors.isNotEmpty()) SensorsRow(tile.sensors, nameColor, subColor)
                        if (tile.chips.isNotEmpty()) ChipsRow(tile.chips, vm)
                    }
                }
            }
            if (dimmer != null) {
                BrightnessBar(
                    level = dimDrag ?: dimmer.value,
                    moonOn = moonZone,
                    tint = tint,
                    subColor = subColor,
                    onPreview = { dimDrag = it },
                    onEnd = {
                        dimDrag?.let(commitDim)
                        dimDrag = null
                    },
                    onSet = commitDim,
                    height = when {
                        tileMaxHeight >= 190.dp -> 54.dp
                        tileMaxHeight >= 150.dp -> 38.dp
                        else -> 26.dp
                    },
                )
            }
        }
        // live readout while dimming — says "Moon" in the bottom zone so the
        // mode switch is visible before you lift your finger
        dimDrag?.let { v ->
            Surface(
                shape = RoundedCornerShape(50),
                color = if (moonZone) MoonFill else tint.iconCircle,
                shadowElevation = 2.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (moonZone) {
                        Icon(Icons.Rounded.Bedtime, null, Modifier.size(13.dp), tint = MoonInk)
                    }
                    Text(
                        if (moonZone) "Moon" else "${v.roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (moonZone) MoonInk else tint.iconTint,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        }
    }
}

/* battery-friendly doorbell tile: the cached frame (from the most recent
   ring or peek) fills the whole card, with its age in a corner chip.
   Tapping the tile wakes the camera for ONE fresh frame shown in place —
   that tap and actual rings are the only things that cost Ring battery */
@Composable
private fun DoorbellTileBody(
    tile: TileUi, vm: DashboardViewModel, nameColor: Color, subColor: Color, peekTick: Int,
) {
    var snap by remember(tile.key) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var snapTs by remember(tile.key) { mutableStateOf(0L) }
    var ageText by remember(tile.key) { mutableStateOf("") }
    var fetching by remember(tile.key) { mutableStateOf(false) }
    // keyed on ringAt so a fresh ring re-pulls the new frame right away
    LaunchedEffect(tile.key, vm.ui.ringAt) {
        while (isActive) {
            try {
                vm.cameraSnapshotCached(tile.camera!!.url)?.let { s ->
                    if (s.ts > snapTs) {
                        android.graphics.BitmapFactory
                            .decodeByteArray(s.bytes, 0, s.bytes.size)
                            ?.let { snap = it; snapTs = s.ts }
                    }
                }
            } catch (_: Exception) { /* server briefly away; retry */ }
            if (snapTs > 0) {
                val mins = (System.currentTimeMillis() - snapTs) / 60_000L
                ageText = when {
                    mins < 1 -> "just now"
                    mins < 60 -> "$mins min ago"
                    else -> "${mins / 60} h ago"
                }
            }
            // right after a ring the popup is still grabbing the new frame —
            // check back quickly until we have something, then relax
            delay(if (snap == null) 15_000 else 60_000)
        }
    }
    // tap = one fresh frame from the camera, shown right here in the tile
    LaunchedEffect(peekTick) {
        if (peekTick == 0) return@LaunchedEffect
        fetching = true
        try {
            val bytes = vm.cameraSnapshot(tile.camera!!.url)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let {
                snap = it
                snapTs = System.currentTimeMillis()
                ageText = "just now"
            }
        } catch (_: Exception) { /* camera asleep/offline — keep the old frame */ }
        fetching = false
    }

    val bmp = snap
    Box(Modifier.fillMaxSize()) {
        if (bmp != null) {
            Image(
                bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // legibility scrim behind the header text
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = .55f), Color.Transparent)
                        )
                    )
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Videocam, null,
                    Modifier.size(36.dp),
                    tint = subColor.copy(alpha = .55f),
                )
            }
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                tileIcon(tile.kind, tile.name), null,
                Modifier.size(16.dp),
                tint = if (bmp != null) Color.White else subColor,
            )
            Text(
                tile.name,
                color = if (bmp != null) Color.White else nameColor,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (fetching) {
            CircularProgressIndicator(
                Modifier.align(Alignment.Center).size(28.dp),
                color = if (bmp != null) Color.White else subColor,
                strokeWidth = 3.dp,
            )
        }
        if (ageText.isNotEmpty() || fetching) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = .45f),
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            ) {
                Text(
                    if (fetching) "peeking…" else ageText,
                    color = Color.White.copy(alpha = .9f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun TileHead(
    tile: TileUi, nameColor: Color, subColor: Color, big: Boolean,
    modeControl: SegCtl? = null, onSelectMode: (Int) -> Unit = {},
    // big = a tile with no controls, chips or readings (the Shelly lights, for
    // one). Nothing competes for the space, so the icon carries the tile and
    // gets to be large enough to identify from across the room.
    // sensor tiles color the icon circle by reading (AQ status, hot/cold)
    accentCircle: Color? = null, accentIcon: Color? = null,
    // a stacked Half tile is about 100dp tall: the circle has to come down to
    // the height of the two text lines beside it, or it sets the head's height
    // on its own and takes the room the control below it needs
    compact: Boolean = false,
    // a one-unit tile has no width to spare for "Dining Table Light" on one
    // line. Where the tile is tall enough, wrap; where it isn't (a stacked
    // Half tile), step the name down instead. Either beats "Dining T…"
    narrow: Boolean = false,
    // a control that rides in the head row instead of below it — on a Half
    // tile the head plus a control row plus the brightness bar don't fit, and
    // the control is what gets squeezed out
    trailing: (@Composable () -> Unit)? = null,
) {
    val tint = tintFor(tile.kind)
    val tinted = tile.isOn || alwaysTinted(tile.kind)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (big) 12.dp else if (compact) 8.dp else 10.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = accentCircle ?: if (tinted) tint.iconCircle
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(if (big) 64.dp else if (compact) 34.dp else 40.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    tileIcon(tile.kind, tile.name), null,
                    Modifier.size(if (big) 34.dp else if (compact) 18.dp else 21.dp),
                    tint = accentIcon ?: if (tinted) tint.iconTint else nameColor,
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                tile.name,
                style = if (narrow && compact) MaterialTheme.typography.titleSmall
                else MaterialTheme.typography.titleMedium,
                color = nameColor,
                maxLines = if (narrow && !compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (tile.sub.isNotEmpty()) {
                if (modeControl != null) {
                    // mode changes rarely (seasonal heat/cool) — tucked behind
                    // a tap on the subtitle instead of a permanent segmented row
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        Row(
                            Modifier.clickable { expanded = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                tile.sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(Icons.Rounded.ArrowDropDown, null, Modifier.size(16.dp), tint = subColor)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            modeControl.options.forEach { (v, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = { onSelectMode(v); expanded = false },
                                    leadingIcon = if (v == modeControl.value) {
                                        { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }
                                    } else null,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        tile.sub,
                        style = if (big) MaterialTheme.typography.bodyMedium
                        else MaterialTheme.typography.bodySmall,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        trailing?.invoke()
        // room is now shown as a row-level label in RoomGroupedGrid, not per tile
    }
}

@Composable
private fun ControlView(
    ctl: Control,
    vm: DashboardViewModel,
    onColor: Color,
    subColor: Color,
    soloStepper: Boolean = false,
    dim: Boolean = false,
    moonTile: TileUi? = null,
    // saturated tile accent for the selected segment; null falls back to the
    // content colour, which is near-black on a light tinted tile
    accent: Color? = null,
    // the control is sharing a Half tile: drop anything the tile head already
    // says rather than shrink the control itself into illegibility
    compact: Boolean = false,
    // …and the same where the tile is one unit wide: a tall narrow shutter
    // spends its height on the window, not on repeating its position
    narrow: Boolean = false,
) {
    // controls on an off tile fade out so on/off reads at a glance from
    // across the room — a bold 100% brightness bar on an off light lies
    val c = if (dim) onColor.copy(alpha = .45f) else onColor
    val s = if (dim) subColor.copy(alpha = .45f) else subColor
    // the accent has to fade too, or an off AC shows a bright blue "Low" next
    // to greyed-out everything else and reads as though the fan were running
    val a = if (dim) accent?.copy(alpha = .30f) else accent
    when (ctl) {
        // the moon pill (if any) lives in the warmth row's label slot
        is SliderCtl -> if (ctl.warm) WarmthDots(ctl, vm, c, s, moonTile)
            else SliderRow(ctl, vm, c, s, dim)
        is SegCtl -> SegRow(ctl, vm, c, s, a)
        is StepCtl -> StepperRow(ctl, vm, c, s, big = soloStepper)
        is CurtainCtl -> CurtainRow(ctl, vm, c, s, compact || narrow)
    }
}

/* slim always-visible level bar at the foot of a dimmable tile: makes the
   current brightness unambiguous (the card fill alone reads as "just a
   tinted tile" at 100%) and doubles as a precise drag/tap target */
@Composable
private fun BrightnessBar(
    level: Float,
    moonOn: Boolean,
    tint: TintSet,
    subColor: Color,
    onPreview: (Float) -> Unit,
    onEnd: () -> Unit,
    onSet: (Float) -> Unit,
    // a light tile carries a name, a warmth row and this — on a full-height
    // tile that left a hole in the middle. The bar is the control you
    // actually reach for, so it takes the slack instead of the void keeping it
    height: Dp = 26.dp,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(subColor.copy(alpha = 0.16f))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { off ->
                        onPreview((off.x / size.width * 100f).coerceIn(1f, 100f))
                    },
                    onHorizontalDrag = { change, _ ->
                        onPreview((change.position.x / size.width * 100f).coerceIn(1f, 100f))
                    },
                    onDragEnd = { onEnd() },
                    onDragCancel = { onEnd() },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    onSet((off.x / size.width * 100f).coerceIn(1f, 100f))
                }
            },
    ) {
        // in moonlight the bar shows a short stub at the very bottom of its
        // travel rather than the real brightness: the light IS at the bottom
        // of its range, and a near-empty bar is the honest picture of that
        val frac = if (moonOn) 0.13f else (level / 100f).coerceIn(0f, 1f)
        if (frac > 0.02f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(frac)
                    .clip(RoundedCornerShape(height / 2))
                    .background(if (moonOn) MoonFill else tint.iconCircle)
            ) {
                // grab handle at the fill's leading edge
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 5.dp)
                        .width(4.dp)
                        .fillMaxHeight(0.55f)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                )
            }
        }
        Text(
            if (moonOn) "Moon" else "${level.roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = when {
                moonOn -> MoonInk
                frac > 0.18f -> tint.iconTint
                else -> subColor
            },
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp),
        )
    }
}

/* warmth as four fixed color-temperature stops — presets beat a fiddly
   slider on a wall panel. min..max maps cool..warm on both HomeKit (mireds)
   and Yeelight (0-100 warmth) scales, so fractions work for either. */
/* tiny 24h trend line under a sensor hero — min/max-normalized so the shape
   always uses the full height, with a soft gradient fill below the line */
@Composable
private fun Sparkline(points: List<Pair<Long, Double>>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val minV = points.minOf { it.second }
        val maxV = points.maxOf { it.second }
        val span = (maxV - minV).takeIf { it > 0.0001 }
        val t0 = points.first().first
        val tSpan = (points.last().first - t0).coerceAtLeast(1L).toFloat()
        val pad = 3.dp.toPx()
        fun x(ts: Long) = (ts - t0) / tSpan * size.width
        fun y(v: Double): Float {
            // constant series draws as a flat mid-line
            val f = if (span == null) 0.5f else ((v - minV) / span).toFloat()
            return size.height - pad - f * (size.height - 2 * pad)
        }
        val line = Path()
        points.forEachIndexed { i, (ts, v) ->
            if (i == 0) line.moveTo(x(ts), y(v)) else line.lineTo(x(ts), y(v))
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(x(points.last().first), size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(
            listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0f)),
            endY = size.height,
        ))
        drawPath(line, color, style = Stroke(
            width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round,
        ))
    }
}

@Composable
private fun MoonPill(tile: TileUi, vm: DashboardViewModel, subColor: Color, modifier: Modifier = Modifier) {
    val moonOn = tile.moon?.on == true
    val haptics = LocalHapticFeedback.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    Surface(
        onClick = {
            if (prefs.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            vm.toggleMoon(tile)
        },
        shape = RoundedCornerShape(50),
        color = if (moonOn) Color(0xFF3A3563)
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        // off state gets an edge so it reads as a pressable button, not a
        // status chip — a missed tap here toggles the whole light tile
        border = if (moonOn) null else BorderStroke(1.dp, subColor.copy(alpha = 0.35f)),
        // pad the touchable area out to the 48dp material target even though
        // the pill draws smaller
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                Icons.Rounded.Bedtime, "Moonlight mode",
                Modifier.size(21.dp),
                tint = if (moonOn) Color(0xFFC9C2FF) else subColor,
            )
        }
    }
}

@Composable
private fun WarmthDots(
    ctl: SliderCtl, vm: DashboardViewModel, onColor: Color, subColor: Color,
    moonTile: TileUi? = null,
    // riding in the head row of a Half tile: no label (the head names the
    // light already) and smaller targets, so the row stays the head's height
    compact: Boolean = false,
) {
    val presets = listOf(0f, 1f / 3f, 2f / 3f, 1f).map { ctl.min + (ctl.max - ctl.min) * it }
    val dotColors = listOf(
        Color(0xFFBCD9FF), Color(0xFFEFF2F7), Color(0xFFFFE9C0), Color(0xFFFFB84D),
    )
    val nearest = presets.minByOrNull { abs(it - ctl.value) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (moonTile?.moon != null) {
            // moonlight matters more than the label on these lights — the
            // pill takes over the label slot (same width keeps rows aligned)
            MoonPill(
                moonTile, vm, subColor,
                if (compact) Modifier.width(52.dp).height(32.dp)
                else Modifier.width(66.dp).height(44.dp),
            )
            Spacer(Modifier.width(8.dp))
        } else if (!compact) Text(
            ctl.label,
            style = MaterialTheme.typography.bodySmall,
            color = subColor,
            modifier = Modifier.width(66.dp),
            maxLines = 1,
        )
        if (!compact) Spacer(Modifier.weight(1f))
        Row(
            // swallow horizontal drags so a brightness drag wandering over
            // (or starting on) the dots can't fire a preset by mistake —
            // the dots only respond to a clean tap
            modifier = Modifier.pointerInput(Unit) {
                detectHorizontalDragGestures(onHorizontalDrag = { _, _ -> })
            },
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            presets.forEachIndexed { i, v ->
                val selected = v == nearest
                Box(
                    Modifier
                        .size(
                            if (compact) (if (selected) 28.dp else 23.dp)
                            else (if (selected) 34.dp else 28.dp)
                        )
                        .clip(CircleShape)
                        .background(dotColors[i])
                        .then(
                            if (selected) Modifier.border(2.5.dp, onColor, CircleShape)
                            else Modifier
                        )
                        .clickable {
                            val send = v.roundToInt()
                            if (ctl.yl != null) vm.setYeelight(ctl.yl, send)
                            else vm.sendChars(ctl.targets, send)
                        }
                )
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
private fun SliderRow(
    ctl: SliderCtl, vm: DashboardViewModel, onColor: Color, subColor: Color,
    dim: Boolean = false,
) {
    var drag by remember(ctl.id) { mutableStateOf<Float?>(null) }
    val shown = drag ?: ctl.value
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            ctl.label,
            style = MaterialTheme.typography.bodySmall,
            color = subColor,
            modifier = Modifier.width(66.dp),
            maxLines = 1,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            // chunky pill-shaped track, easier to see and grab than the M3
            // default; warm sliders show a static color-temperature gradient,
            // plain sliders show a proper filled-vs-unfilled fraction
            val fraction = ((shown - ctl.min) / (ctl.max - ctl.min).coerceAtLeast(0.0001f))
                .coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (ctl.warm) {
                            val a = if (dim) 0.35f else 1f
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFBCD9FF).copy(alpha = a),
                                    Color(0xFFFFF3DA).copy(alpha = a),
                                    Color(0xFFFFB84D).copy(alpha = a),
                                )
                            )
                        } else Brush.horizontalGradient(listOf(subColor.copy(alpha = 0.22f), subColor.copy(alpha = 0.22f)))
                    )
            )
            if (!ctl.warm) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(12.dp)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(6.dp))
                        .background(onColor)
                )
            }
            Slider(
                value = shown.coerceIn(ctl.min, ctl.max),
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { v ->
                        if (ctl.yl != null) vm.setYeelight(ctl.yl, v.roundToInt())
                        else vm.sendChars(ctl.targets, v.roundToInt())
                    }
                    drag = null
                },
                valueRange = ctl.min..ctl.max,
                colors = SliderDefaults.colors(
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                ),
                modifier = Modifier.height(40.dp),
            )
        }
        Text(
            "${shown.roundToInt()}${ctl.unit}",
            style = MaterialTheme.typography.titleSmall,
            color = onColor,
            modifier = Modifier.width(42.dp),
            textAlign = TextAlign.End,
            maxLines = 1,
        )
    }
}

@Composable
private fun SegRow(
    ctl: SegCtl, vm: DashboardViewModel, onColor: Color, subColor: Color,
    accent: Color? = null,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(40.dp)) {
        ctl.options.forEachIndexed { i, (v, label) ->
            val selected = ctl.value == v
            SegmentedButton(
                selected = selected,
                onClick = {
                    vm.sendChars(ctl.targets, v)
                    // a preset can be two settings at once (Turbo = manual + full fan)
                    ctl.alsoValues[v]?.let { extra ->
                        if (ctl.alsoTargets.isNotEmpty()) vm.sendChars(ctl.alsoTargets, extra)
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = ctl.options.size),
                icon = { SegmentedButtonDefaults.Icon(selected) },
                border = BorderStroke(1.dp, subColor.copy(alpha = .35f)),
                colors = SegmentedButtonDefaults.colors(
                    // fill with the tile's content color so the selection is
                    // unmistakable on plain and tinted tiles, light or dark —
                    // surfaceBright vanished against a light tile
                    activeContainerColor = accent ?: onColor,
                    activeContentColor = (accent ?: onColor).let {
                        if (it.luminance() > 0.5f) Color(0xFF1C1B1F) else Color.White
                    },
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = onColor,
                ),
                label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun StepperRow(
    ctl: StepCtl, vm: DashboardViewModel, onColor: Color, subColor: Color,
    big: Boolean = false,
) {
    if (big) {
        // the only stepper on the card (the common case: fixed Cool or Heat
        // mode) gets a big, unlabeled, centered control instead of a plain row
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(
                onClick = { bump(ctl, vm, -1) },
                modifier = Modifier.size(48.dp),
            ) { Icon(Icons.Rounded.Remove, "decrease", Modifier.size(22.dp)) }
            Text(
                "${trimNum(ctl.value)}°",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Medium,
                color = onColor,
            )
            FilledTonalIconButton(
                onClick = { bump(ctl, vm, +1) },
                modifier = Modifier.size(48.dp),
            ) { Icon(Icons.Rounded.Add, "increase", Modifier.size(22.dp)) }
        }
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            ctl.label,
            style = MaterialTheme.typography.bodySmall,
            color = subColor,
            modifier = Modifier.width(66.dp),
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = { bump(ctl, vm, -1) },
            modifier = Modifier.size(36.dp),
        ) { Icon(Icons.Rounded.Remove, "decrease", Modifier.size(18.dp)) }
        Text(
            "${trimNum(ctl.value)}°",
            style = MaterialTheme.typography.titleMedium,
            color = onColor,
            modifier = Modifier.width(56.dp),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(
            onClick = { bump(ctl, vm, +1) },
            modifier = Modifier.size(36.dp),
        ) { Icon(Icons.Rounded.Add, "increase", Modifier.size(18.dp)) }
    }
}

private fun bump(ctl: StepCtl, vm: DashboardViewModel, dir: Int) {
    var v = ctl.value + dir * ctl.step
    v = v.coerceIn(ctl.min, ctl.max)
    v = (v * 10).roundToInt() / 10.0
    vm.sendChars(ctl.targets, if (v == v.toLong().toDouble()) v.toLong() else v)
}

/* draggable curtain over a small window scene: the fabric is anchored left
   and its leading edge recedes right→left as it opens (0% = fully covered,
   100% = fully gathered left, window visible), mirroring the physical
   curtain. Tap or drag the window to set the position — the interaction is
   unchanged from before, just layered over a decorative Canvas instead of a
   plain gradient bar. */
// a HAP curtain writes a characteristic; a Shelly roller goes through the
// dashboard server instead, since it isn't on the bridge at all
private fun commitCurtain(vm: DashboardViewModel, ctl: CurtainCtl, v: Float) {
    val pos = v.roundToInt()
    if (ctl.shelly != null) vm.setShellyPos(ctl.shelly, pos)
    else vm.sendChars(ctl.targets, pos)
}

@Composable
private fun CurtainRow(
    ctl: CurtainCtl,
    vm: DashboardViewModel,
    onColor: Color,
    subColor: Color,
    compact: Boolean = false,
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var drag by remember(ctl.id) { mutableStateOf<Float?>(null) }
    // poll updates and taps glide to the new position; while a finger is
    // down the raw drag value keeps the fabric 1:1 under it
    val settled by animateFloatAsState(ctl.value.coerceIn(0f, 100f), label = "curtainPos")
    val open = (drag ?: settled).coerceIn(0f, 100f)
    val dragging = drag != null

    // fills whatever height the tile gives it (Half-height tiles included)
    // instead of a fixed size that would force scrolling in a compact tile
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // in a Half tile this row costs a quarter of the height to repeat the
        // position the tile head already shows — the window itself is the
        // thing worth the space, and it's also the drag affordance
        if (!compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (open <= 1f) "Closed" else "${open.roundToInt()}% open",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (dragging) FontWeight.Bold else null,
                    color = onColor,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "drag to move",
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                )
            }
        }
        val fabricColors = listOf(
            Color(0xFFB79CFF).copy(alpha = 0.55f),
            Color(0xFF8B5CF6).copy(alpha = 0.72f),
            Color(0xFFD8C7FF).copy(alpha = 0.55f),
        )
        val pleatDark = Color(0xFF4B2E9E).copy(alpha = 0.25f)
        val pleatLight = Color.White.copy(alpha = 0.30f)
        val gripColor = Color(0xFF6D4DFF)
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .then(
                    // a shutter's fabric hangs from the top, so its travel is
                    // the vertical axis and the drag has to follow it
                    if (ctl.vertical) Modifier.pointerInput(ctl.id) {
                        detectVerticalDragGestures(
                            onDragStart = { off ->
                                drag = ((1f - off.y / size.height) * 100f).coerceIn(0f, 100f)
                            },
                            onVerticalDrag = { change, _ ->
                                drag = ((1f - change.position.y / size.height) * 100f)
                                    .coerceIn(0f, 100f)
                            },
                            onDragEnd = {
                                drag?.let { v -> commitCurtain(vm, ctl, v) }
                                if (prefs.hapticFeedback) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                drag = null
                            },
                            onDragCancel = { drag = null },
                        )
                    } else Modifier.pointerInput(ctl.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { off ->
                                drag = ((1f - off.x / size.width) * 100f).coerceIn(0f, 100f)
                            },
                            onHorizontalDrag = { change, _ ->
                                drag = ((1f - change.position.x / size.width) * 100f)
                                    .coerceIn(0f, 100f)
                            },
                            onDragEnd = {
                                drag?.let { v -> commitCurtain(vm, ctl, v) }
                                if (prefs.hapticFeedback) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                drag = null
                            },
                            onDragCancel = { drag = null },
                        )
                    }
                )
                .pointerInput("${ctl.id}:tap") {
                    detectTapGestures { off ->
                        val v = if (ctl.vertical) (1f - off.y / size.height) * 100f
                        else (1f - off.x / size.width) * 100f
                        commitCurtain(vm, ctl, v.coerceIn(0f, 100f))
                    }
                }
        ) {
            // window scene: sky, soft outdoor shapes, frame, top rail
            Canvas(Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                drawRect(Brush.verticalGradient(listOf(Color(0xFFCFE7FF), Color(0xFFF2F8FF))))
                drawCircle(Color(0xFFE3F0D2), radius = w * 0.22f, center = Offset(w * 0.18f, h * 1.02f))
                drawCircle(Color(0xFFD8ECC8), radius = w * 0.20f, center = Offset(w * 0.55f, h * 1.05f))
                drawCircle(Color(0xFFE3F0D2), radius = w * 0.18f, center = Offset(w * 0.85f, h * 1.0f))
                val frame = Color.White.copy(alpha = 0.75f)
                drawRect(frame, topLeft = Offset(w * 0.49f, 0f), size = Size(3f, h))
                drawRect(frame, topLeft = Offset(0f, h * 0.5f), size = Size(w, 3f))
                drawRect(Color(0xFFEDEBF7), topLeft = Offset(0f, 0f), size = Size(w, 8f))
            }

            val fraction = (1f - open / 100f).coerceIn(0.03f, 1f)
            // fabric — pinned to the head rail (left for a curtain, top for a
            // shutter) and receding as it opens; leading edge rounded so it
            // sits visually above the window. A shutter's slats run across
            // the travel, a curtain's pleats run along it.
            Box(
                Modifier
                    .then(
                        if (ctl.vertical) Modifier.fillMaxWidth().fillMaxHeight(fraction)
                        else Modifier.fillMaxHeight().fillMaxWidth(fraction)
                    )
                    .clip(
                        if (ctl.vertical) RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                        else RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)
                    )
                    .background(
                        if (ctl.vertical) Brush.verticalGradient(fabricColors)
                        else Brush.horizontalGradient(fabricColors)
                    )
                    .drawBehind {
                        val step = 15.dp.toPx()
                        val inset = 6.dp.toPx()
                        if (ctl.vertical) {
                            var y = 10.dp.toPx()
                            while (y < size.height - 4.dp.toPx()) {
                                drawLine(
                                    pleatDark,
                                    Offset(inset, y), Offset(size.width - inset, y),
                                    strokeWidth = 2.5f,
                                )
                                drawLine(
                                    pleatLight,
                                    Offset(inset, y + step / 2f),
                                    Offset(size.width - inset, y + step / 2f),
                                    strokeWidth = 1.5f,
                                )
                                y += step
                            }
                        } else {
                            var x = 10.dp.toPx()
                            while (x < size.width - 4.dp.toPx()) {
                                drawLine(
                                    pleatDark,
                                    Offset(x, inset), Offset(x, size.height - inset),
                                    strokeWidth = 2.5f,
                                )
                                drawLine(
                                    pleatLight,
                                    Offset(x + step / 2f, inset),
                                    Offset(x + step / 2f, size.height - inset),
                                    strokeWidth = 1.5f,
                                )
                                x += step
                            }
                        }
                    }
            )
            // grip + edge shadow live outside the clipped fabric so the pill
            // can overhang the leading edge and stay visible fully closed
            Box(
                Modifier.then(
                    if (ctl.vertical) Modifier.fillMaxWidth().fillMaxHeight(fraction)
                    else Modifier.fillMaxHeight().fillMaxWidth(fraction)
                ),
            ) {
                // soft shadow the fabric casts onto the window
                Box(
                    Modifier
                        .align(if (ctl.vertical) Alignment.BottomCenter else Alignment.CenterEnd)
                        .then(
                            if (ctl.vertical) Modifier.offset(y = 6.dp).height(12.dp).fillMaxWidth()
                            else Modifier.offset(x = 12.dp).width(12.dp).fillMaxHeight()
                        )
                        .background(
                            if (ctl.vertical) Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.10f), Color.Transparent)
                            ) else Brush.horizontalGradient(
                                listOf(Color.Black.copy(alpha = 0.10f), Color.Transparent)
                            )
                        )
                )
                // pill grip on the leading edge — the bottom rail of a shutter
                Box(
                    Modifier
                        .align(if (ctl.vertical) Alignment.BottomCenter else Alignment.CenterEnd)
                        .then(
                            // sits just inside the bottom rail rather than
                            // straddling it: a closed shutter fills the tile,
                            // so anything overhanging lands outside the card
                            if (ctl.vertical) Modifier.offset(y = (-5).dp).fillMaxWidth(0.5f).height(11.dp)
                            else Modifier.offset(x = 5.dp).fillMaxHeight(0.5f).width(11.dp)
                        )
                        .shadow(3.dp, RoundedCornerShape(6.dp))
                        .background(gripColor)
                ) {
                    Box(
                        Modifier
                            .align(if (ctl.vertical) Alignment.TopCenter else Alignment.CenterStart)
                            .then(
                                if (ctl.vertical) Modifier.padding(top = 2.dp)
                                    .height(2.dp).fillMaxWidth(0.72f)
                                else Modifier.padding(start = 2.dp)
                                    .width(2.dp).fillMaxHeight(0.72f)
                            )
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color.White.copy(alpha = 0.45f))
                    )
                    if (ctl.vertical) {
                        Row(
                            Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            repeat(3) {
                                Box(
                                    Modifier
                                        .size(2.5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.8f))
                                )
                            }
                        }
                    } else {
                        Column(
                            Modifier.align(Alignment.Center),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            repeat(3) {
                                Box(
                                    Modifier
                                        .size(2.5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.8f))
                                )
                            }
                        }
                    }
                }
                if (dragging) {
                    // floating readout that tracks the grip while the finger
                    // may be covering the header text
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gripColor,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(if (ctl.vertical) Alignment.BottomEnd else Alignment.TopEnd)
                            .then(
                                if (ctl.vertical) Modifier.offset(x = (-6).dp, y = 16.dp)
                                else Modifier.offset(x = 12.dp, y = 5.dp)
                            ),
                    ) {
                        Text(
                            "${open.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsRow(chips: List<ChipUi>, vm: DashboardViewModel) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        chips.forEach { chip ->
            val isMoonlight = chip.yl?.prop == "moon"
            FilterChip(
                selected = chip.on,
                onClick = {
                    val v = !chip.on
                    if (chip.yl != null) vm.setYeelight(chip.yl, v)
                    else vm.sendChars(chip.targets, if (chip.isActive) (if (v) 1 else 0) else v)
                },
                label = { Text(chip.label, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = if (isMoonlight) {
                    { Icon(Icons.Rounded.Bedtime, null, Modifier.size(16.dp)) }
                } else null,
                colors = if (isMoonlight) FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF3A3563),
                    selectedLabelColor = Color(0xFFE3DFFF),
                    selectedLeadingIconColor = Color(0xFFC9C2FF),
                ) else FilterChipDefaults.filterChipColors(),
            )
        }
    }
}

private fun airQualityPillColor(label: String): Color = when (label) {
    "Excellent", "Good" -> Color(0xFF34A853)
    "Fair" -> Color(0xFFF29900)
    "Inferior", "Poor" -> Color(0xFFD93025)
    else -> Color(0xFF9AA0A6)
}

// WHO-ish PM2.5 bands, same palette as airQualityPillColor
private fun pm25Status(v: Double): Pair<String, Color> = when {
    v <= 12 -> "Good" to Color(0xFF34A853)
    v <= 35 -> "Moderate" to Color(0xFFF29900)
    else -> "Poor" to Color(0xFFD93025)
}

// moonlight sits at the bottom of the dimmer's travel: drag below this and the
// light switches mode rather than just going very dim. Same indigo the moon
// pill uses, so the two routes to the mode look like the same thing.
private const val MOON_EDGE = 6f
private val MoonFill = Color(0xFF3A3563)
private val MoonInk = Color(0xFFC9C2FF)

private val BandGreen = Color(0xFF34A853)

// neutral band for a reading the device isn't actually reporting
private val OfflineGray = Color(0xFF9AA0A6)

// nursery comfort bands, same palette as the PM2.5 bands. The comfy range
// is user-set (Settings > Baby room comfort, default 18–22 °C); amber
// covers 2° below / 4° above it, red anything beyond
private fun tempStatus(v: Double, lo: Int, hi: Int): Pair<String, Color> = when {
    v < lo - 2 -> "Cold" to Color(0xFFD93025)
    v < lo -> "Cool" to Color(0xFFF29900)
    v <= hi -> "Comfy" to BandGreen
    v <= hi + 4 -> "Warm" to Color(0xFFF29900)
    else -> "Hot" to Color(0xFFD93025)
}

// 40–60 % is the comfortable-nursery band; dry winter air reads amber/red
private fun humidityStatus(v: Double): Color = when {
    v in 40.0..60.0 -> BandGreen
    v in 30.0..70.0 -> Color(0xFFF29900)
    else -> Color(0xFFD93025)
}

// droplet + % pill, tinted by the 40–60 % comfort band
@Composable
private fun HumidityPill(s: SensorUi, subColor: Color, nameColor: Color) {
    val hColor = s.value.toDoubleOrNull()?.let { humidityStatus(it) }
    Surface(
        shape = RoundedCornerShape(50),
        color = hColor?.copy(alpha = 0.18f) ?: subColor.copy(alpha = 0.14f),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(Icons.Rounded.WaterDrop, null, Modifier.size(14.dp), tint = hColor ?: subColor)
            Text(
                "${s.value}${s.unit}",
                style = MaterialTheme.typography.labelMedium,
                color = hColor ?: nameColor,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

// dot + label pill used for sensor status bands (AQ, nursery temp)
@Composable
private fun StatusPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.18f), modifier = modifier) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SensorsRow(sensors: List<SensorUi>, onColor: Color, subColor: Color) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        sensors.forEach { s ->
            if (s.kind == SensorKind.AIR_QUALITY) {
                val pillColor = airQualityPillColor(s.value)
                Surface(shape = RoundedCornerShape(50), color = pillColor.copy(alpha = 0.18f)) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(sensorIcon(s.kind), null, Modifier.size(13.dp), tint = pillColor)
                        Text(
                            "${s.value} Air Quality",
                            style = MaterialTheme.typography.labelSmall,
                            color = pillColor,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(sensorIcon(s.kind), null, Modifier.size(15.dp), tint = subColor)
                    Text(
                        s.value,
                        style = MaterialTheme.typography.titleSmall,
                        color = onColor,
                    )
                    if (s.unit.isNotEmpty()) {
                        Text(s.unit, style = MaterialTheme.typography.labelSmall, color = subColor)
                    }
                }
            }
        }
    }
}
