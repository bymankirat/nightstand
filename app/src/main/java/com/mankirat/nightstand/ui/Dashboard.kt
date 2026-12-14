package com.mankirat.nightstand.ui

import android.Manifest
import android.content.ComponentName
import android.net.Uri
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import android.provider.Settings as Sys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mankirat.nightstand.data.CalEvent
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.media.MediaListener
import com.mankirat.nightstand.weather.Sky
import com.mankirat.nightstand.weather.Weather
import com.mankirat.nightstand.weather.describe
import com.mankirat.nightstand.weather.skyOf
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val ORANGE = Color(0xFFFF9F0A)
private val RED = Color(0xFFFF453A)
private val GREEN = Color(0xFF30D158)
private val BLUE = Color(0xFF0A84FF)
private val YELLOW = Color(0xFFFFCC00)

private class TileSpec(val weight: Float, val content: @Composable (Modifier) -> Unit)

/** One landscape screen: the clock on the left, frosted tiles on the right, over the live sky. */
@Composable
fun DashboardScreen(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, act: MainActivity) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val light = LocalLight.current
    var shortcuts by remember { mutableStateOf(false) }
    val rows = tileRows(vm, s, battery, w) { shortcuts = true }

    CompositionLocalProvider(LocalContentColor provides if (light) Color(0xFF15171C) else Color.White) {
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 22.dp, vertical = 18.dp),
        ) {
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    ClockPanel(vm, s, now, w, act, Modifier.weight(0.37f).fillMaxHeight())
                    TileGrid(rows, Modifier.weight(0.63f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    ClockPanel(vm, s, now, w, act, Modifier.fillMaxWidth().height(330.dp))
                    TileGrid(rows, Modifier.fillMaxWidth().height((rows.size * 140).dp))
                }
            }
        }
        if (shortcuts) ShortcutsDialog(vm, s) { shortcuts = false }
    }
}

private fun tileRows(vm: MainViewModel, s: Settings, battery: Battery, w: Weather?, openShortcuts: () -> Unit): List<List<TileSpec>> {
    val on = s.widgets
    val r1 = buildList {
        if ("weather" in on) add(TileSpec(2f) { m -> WeatherTile(vm, s, w, m) })
        if ("music" in on) add(TileSpec(2f) { m -> MusicTile(vm, s, m) })
    }
    val r2 = buildList {
        if ("alarms" in on) add(TileSpec(1f) { m -> AlarmTile(vm, s, m) })
        if ("calendar" in on) add(TileSpec(2f) { m -> CalendarTile(vm, s, m) })
        if ("battery" in on) add(TileSpec(1f) { m -> BatteryTile(battery, m) })
    }
    val r3 = buildList {
        if ("shortcuts" in on) {
            add(TileSpec(1f) { m -> BraveTile(m) })
            add(TileSpec(1f) { m -> VideosTile(m) })
        }
        add(TileSpec(1f) { m -> TimerTile(vm, s, m) })
        if ("shortcuts" in on) add(TileSpec(1f) { m -> ShortcutsTile(s, m, openShortcuts) })
    }
    return listOf(r1, r2, r3).filter { it.isNotEmpty() }
}

@Composable
private fun TileGrid(rows: List<List<TileSpec>>, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { t -> t.content(Modifier.weight(t.weight).fillMaxHeight()) }
            }
        }
    }
}

// ------------------------------------------------------------------ building blocks

/**
 * A frosted-glass tile in the Apple Home style. "Active" tiles turn bright white, like a light
 * that is switched on. Tiles shrink a little when pressed.
 */
@Composable
private fun Tile(
    modifier: Modifier,
    active: Boolean = false,
    background: (@Composable BoxScope.() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val light = LocalLight.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "press")
    val glass = when {
        active -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.97f), Color.White.copy(alpha = 0.90f)))
        light -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.70f), Color.White.copy(alpha = 0.50f)))
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.09f)))
    }
    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        contentColor = if (active) Color(0xFF111216) else LocalContentColor.current,
        border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = if (light) 0.7f else 0.16f)),
        interactionSource = src,
    ) {
        Box(Modifier.fillMaxSize().background(glass)) {
            if (background != null) background()
            Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween, content = content)
        }
    }
}

@Composable
private fun TileIcon(icon: ImageVector, accent: Color, active: Boolean) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(if (active) accent else LocalContentColor.current.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (active) Color.White else LocalContentColor.current)
    }
}

@Composable
private fun TileText(title: String, sub: String?) {
    Column {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, letterSpacing = (-0.2).sp)
        if (sub != null) {
            Text(sub, fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = 0.62f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CircleBtn(size: Dp, icon: ImageVector, filled: Boolean = false, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) ink else ink.copy(alpha = 0.16f),
        contentColor = if (filled) (if (ink.luminance() > 0.5f) Color.Black else Color.White) else ink,
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(size * 0.56f)) }
    }
}

// ------------------------------------------------------------------ left: the clock

@Composable
private fun ClockPanel(vm: MainViewModel, s: Settings, now: LocalDateTime, w: Weather?, act: MainActivity, modifier: Modifier) {
    val ctx = LocalContext.current
    val time = now.toLocalTime()
    val here = now.atZone(ZoneId.systemDefault())
    val light = LocalLight.current
    Column(modifier) {
        Text(greeting(now, s.userName), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = muted(0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val px = minOf(maxWidth.value / (if (s.use24h) 2.45f else 2.95f), 170f)
            val size = (px / LocalDensity.current.fontScale).sp
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    clockText(time, s.use24h), fontSize = size, lineHeight = size * 1.02f, fontWeight = FontWeight.ExtraLight,
                    letterSpacing = (-3).sp, maxLines = 1, softWrap = false,
                )
                if (!s.use24h) {
                    Text(ampm(time), fontSize = size * 0.18f, fontWeight = FontWeight.Medium, color = muted(), modifier = Modifier.padding(start = 6.dp, bottom = 14.dp))
                } else if (s.showSeconds) {
                    Text(now.second.toString().padStart(2, '0'), fontSize = size * 0.2f, color = muted(), modifier = Modifier.padding(start = 6.dp, bottom = 14.dp))
                }
            }
        }
        Text(dateText(now.toLocalDate()), fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        if (w != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(skyOf(w.code), w.isDay, 20.dp)
                Spacer(Modifier.width(8.dp))
                Text("${w.temp.roundToInt()}°  ${describe(w.code)}", fontSize = 16.sp, color = muted(0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if ("world" in s.widgets && s.worldZones.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            val line = s.worldZones.take(2).mapNotNull { z ->
                runCatching { here.withZoneSameInstant(ZoneId.of(z)) }.getOrNull()?.let {
                    z.substringAfterLast('/').replace('_', ' ') + " " + fmtHM(it.hour, it.minute, s.use24h)
                }
            }.joinToString("   ·   ")
            Text(line, fontSize = 14.sp, color = muted(0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        // The dock: one frosted capsule holding the quick controls.
        val quick = "quick" in s.widgets
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = if (light) 0.7f else 0.16f)),
            contentColor = LocalContentColor.current,
            modifier = Modifier.fillMaxWidth().height(58.dp),
        ) {
            Row(
                Modifier.fillMaxSize().background(
                    if (light) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.5f)))
                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))),
                ).padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockBtn(Icons.Rounded.NightsStay) { vm.go(Screen.AMBIENT) }
                if (quick) {
                    DockBtn(Icons.Rounded.Wifi) { ctx.openAction(if (Build.VERSION.SDK_INT >= 29) Sys.Panel.ACTION_WIFI else Sys.ACTION_WIFI_SETTINGS) }
                    DockBtn(Icons.Rounded.Bluetooth) { ctx.openAction(Sys.ACTION_BLUETOOTH_SETTINGS) }
                    DockBtn(Icons.Rounded.Brightness6) {
                        val steps = listOf(-1f, 0.15f, 0.4f, 0.75f, 1f)
                        val i = steps.indexOfFirst { abs(it - s.dashBrightness) < 0.01f }
                        vm.updateSettings { it.copy(dashBrightness = steps[(i + 1).mod(steps.size)]) }
                    }
                }
                DockBtn(Icons.Rounded.Settings) { vm.go(Screen.SETTINGS) }
                DockBtn(Icons.Rounded.PowerSettingsNew) { act.exitToPhone() }
            }
        }
    }
}

@Composable
private fun DockBtn(icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Color.Transparent, contentColor = LocalContentColor.current, modifier = Modifier.size(46.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(23.dp)) }
    }
}

// ------------------------------------------------------------------ tiles

private fun weatherTint(w: Weather): List<Color> {
    val sky = skyOf(w.code)
    val wet = sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM
    val grey = sky == Sky.CLOUDY || sky == Sky.FOG
    return when {
        !w.isDay && (wet || grey) -> listOf(Color(0xFF1E2740), Color(0xFF39445E))
        !w.isDay -> listOf(Color(0xFF0B1638), Color(0xFF26336B))
        wet -> listOf(Color(0xFF3A4A5E), Color(0xFF5A6C82))
        grey -> listOf(Color(0xFF5B6878), Color(0xFF8592A2))
        sky == Sky.SNOW -> listOf(Color(0xFF7D93AE), Color(0xFFAFC1D6))
        else -> listOf(Color(0xFF2D7FE0), Color(0xFF64B1F2))
    }
}

private fun hourLabel(hhmm: String, h24: Boolean): String {
    val h = hhmm.take(2).toIntOrNull() ?: return hhmm
    if (h24) return hhmm.take(2)
    return when {
        h == 0 -> "12AM"
        h < 12 -> "${h}AM"
        h == 12 -> "12PM"
        else -> "${h - 12}PM"
    }
}

@Composable
private fun WeatherTile(vm: MainViewModel, s: Settings, w: Weather?, modifier: Modifier) {
    val tint = w?.let { weatherTint(it) }
    val tintBg: (@Composable BoxScope.() -> Unit)? = if (tint == null) null else {
        { Box(Modifier.fillMaxSize().background(Brush.linearGradient(tint.map { it.copy(alpha = 0.78f) }))) }
    }
    Tile(
        modifier,
        background = tintBg,
        onClick = { vm.go(Screen.WEATHER) },
    ) {
        if (w == null) {
            TileIcon(Icons.Rounded.WbSunny, YELLOW, false)
            TileText("Weather", "Tap to choose your city")
        } else {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val n = ((maxWidth.value - 112f) / 42f).toInt().coerceIn(0, 6)
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.place.ifBlank { "Weather" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${w.temp.roundToInt()}°", fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
                            val d = w.days.firstOrNull()
                            Text(
                                describe(w.code) + (d?.let { "  H${it.max.roundToInt()}° L${it.min.roundToInt()}°" } ?: ""),
                                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = muted(0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        w.hours.drop(1).take(n).forEach { h ->
                            Column(Modifier.width(42.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(hourLabel(h.time, s.use24h), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = muted(0.75f), maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                WeatherGlyph(skyOf(h.code), h.isDay, 20.dp)
                                Spacer(Modifier.height(4.dp))
                                Text("${h.temp.roundToInt()}°", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Context.openSongInfoSettings() {
    if (Build.VERSION.SDK_INT >= 30) {
        try {
            startActivity(
                Intent(Sys.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Sys.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(this, MediaListener::class.java).flattenToString())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        } catch (e: Exception) {
        }
    }
    openAction(Sys.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}

/** Explains the two taps Android needs before Nightstand may see what's playing. */
@Composable
private fun SongInfoDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Show what's playing") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("To show the song, artist and cover from Meld or any music app, Android needs you to allow it once.")
                Spacer(Modifier.height(12.dp))
                Text("1. Tap Open settings and switch Nightstand on.", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text("2. If the switch is grey or says \"Restricted setting\": tap App info, then the ⋮ menu (top right), then Allow restricted settings. Come back and do step 1 again.", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Text("Android asks this for every app not from the Play Store. Nightstand only reads what's playing; it doesn't read or keep your notifications.", color = muted())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                ctx.openSongInfoSettings()
            }) { Text("Open settings") }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                ctx.openAction(Sys.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
            }) { Text("App info") }
        },
    )
}

@Composable
private fun MusicTile(vm: MainViewModel, s: Settings, modifier: Modifier) {
    val ctx = LocalContext.current
    val m by vm.media.state.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    var explain by remember { mutableStateOf(false) }
    val appPkg = m.pkg ?: s.musicPackage.ifBlank { null }
    val appName = remember(appPkg) { appPkg?.let { ctx.appLabel(it) } }
    val appIcon = remember(appPkg) { appPkg?.let { ctx.appIcon(it) } }
    val art = m.art
    val artImg = remember(art) { art?.asImageBitmap() }

    val artBg: (@Composable BoxScope.() -> Unit)? = if (artImg == null) null else {
        {
            // the album cover, blurred, fills the tile (blur needs Android 12; older phones get a darker cover)
            Image(
                artImg, null,
                Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(34.dp) else Modifier),
                contentScale = ContentScale.Crop,
                alpha = if (Build.VERSION.SDK_INT >= 31) 0.9f else 0.35f,
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
        }
    }
    Tile(
        modifier,
        background = artBg,
        onClick = { if (appPkg == null || !ctx.launchApp(appPkg)) picking = true },
    ) {
        CompositionLocalProvider(LocalContentColor provides if (artImg != null) Color.White else LocalContentColor.current) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(LocalContentColor.current.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        artImg != null -> Image(artImg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        appIcon != null -> Image(appIcon, null, Modifier.fillMaxSize(0.62f))
                        else -> Icon(Icons.Rounded.MusicNote, null, Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        m.title ?: appName ?: "Music", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, letterSpacing = (-0.2).sp,
                    )
                    val artist = m.artist
                    if (!m.access) {
                        Surface(
                            onClick = { explain = true },
                            shape = RoundedCornerShape(50),
                            color = BLUE,
                            contentColor = Color.White,
                            modifier = Modifier.padding(top = 3.dp),
                        ) {
                            Text("Show song", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                    } else {
                        val sub = when {
                            artist != null -> artist
                            m.title != null -> appName ?: ""
                            appName != null -> "Not playing"
                            else -> "Tap to choose your music app"
                        }
                        Text(sub, fontSize = 13.sp, color = muted(0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleBtn(32.dp, Icons.Rounded.SkipPrevious) { vm.media.prev() }
                        CircleBtn(40.dp, if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, filled = true) { vm.media.playPause() }
                        CircleBtn(32.dp, Icons.Rounded.SkipNext) { vm.media.next() }
                    }
                }
            }
        }
    }
    if (explain) SongInfoDialog { explain = false }
    if (picking) {
        AppPickerDialog(
            "Choose your music app",
            onPick = { pkg ->
                vm.updateSettings { it.copy(musicPackage = pkg) }
                picking = false
                ctx.launchApp(pkg)
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun AlarmTile(vm: MainViewModel, s: Settings, modifier: Modifier) {
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val n = next
    Tile(modifier, active = n != null, onClick = { vm.go(Screen.ALARMS) }) {
        TileIcon(Icons.Rounded.Alarm, ORANGE, n != null)
        if (n == null) {
            TileText("Alarm", "Off")
        } else {
            val z = Instant.ofEpochMilli(n).atZone(ZoneId.systemDefault())
            val hours = (n - System.currentTimeMillis()) / 3_600_000L
            val day = alarmWhen(n, s.use24h).substringBefore(' ')
            TileText(fmtHM(z.hour, z.minute, s.use24h), if (hours < 24) "$day · in ${relTime(n).removePrefix("in ")}" else day)
        }
    }
}

private fun eventShort(e: CalEvent, h24: Boolean): String {
    val zone = if (e.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val z = Instant.ofEpochMilli(e.begin).atZone(zone)
    val today = LocalDate.now()
    val day = when (z.toLocalDate()) {
        today -> ""
        today.plusDays(1) -> "Tmrw "
        else -> z.format(DateTimeFormatter.ofPattern("EEE ", Locale.getDefault()))
    }
    return if (e.allDay) day + "all day" else day + fmtHM(z.hour, z.minute, h24)
}

private fun Context.openCalendar() {
    val b = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
    ContentUris.appendId(b, System.currentTimeMillis())
    try {
        startActivity(Intent(Intent.ACTION_VIEW, b.build()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
    }
}

@Composable
private fun CalendarTile(vm: MainViewModel, s: Settings, modifier: Modifier) {
    val ctx = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) vm.refreshEvents()
    }
    Tile(modifier, onClick = { if (!granted) ask.launch(Manifest.permission.READ_CALENDAR) else ctx.openCalendar() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // a little calendar page, like Apple's
            Column(
                Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color.White),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val today = LocalDate.now()
                Box(Modifier.fillMaxWidth().height(11.dp).background(RED), contentAlignment = Alignment.Center) {
                    Text(today.dayOfWeek.getDisplayName(JTextStyle.SHORT, Locale.getDefault()).uppercase(), fontSize = 7.sp, lineHeight = 8.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(today.dayOfMonth.toString(), fontSize = 15.sp, lineHeight = 17.sp, color = Color(0xFF111216), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(10.dp))
            Text(if (granted && events.isNotEmpty()) "Up next" else "Calendar", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        when {
            !granted -> TileText("Your events", "Tap to show them here")
            events.isEmpty() -> TileText("All clear", "Nothing in the next 3 days")
            else -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                events.take(2).forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(if (e.color != 0) Color(e.color) else RED))
                        Spacer(Modifier.width(8.dp))
                        Text(e.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        Text(eventShort(e, s.use24h), fontSize = 12.sp, color = muted(0.62f), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryTile(b: Battery, modifier: Modifier) {
    val ctx = LocalContext.current
    Tile(modifier, onClick = { ctx.openAction(Intent.ACTION_POWER_USAGE_SUMMARY) }) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            // a ring that fills with the charge level
            val ink = LocalContentColor.current
            val ring = if (b.level <= 15 && !b.charging) RED else GREEN
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 3.5.dp.toPx()
                drawArc(ink.copy(alpha = 0.18f), 0f, 360f, false, style = Stroke(stroke), topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke))
                drawArc(ring, -90f, 360f * b.level / 100f, false, style = Stroke(stroke, cap = StrokeCap.Round), topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke))
            }
            Icon(if (b.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull, null, Modifier.size(15.dp))
        }
        TileText("${b.level}%", if (b.charging) "Charging" else "Battery")
    }
}

@Composable
private fun BraveTile(modifier: Modifier) {
    val ctx = LocalContext.current
    val icon = remember { ctx.appIcon(BRAVE) }
    Tile(modifier, onClick = { ctx.openBrave() }) {
        if (icon != null) Image(icon, null, Modifier.size(34.dp)) else TileIcon(Icons.Rounded.Language, ORANGE, false)
        TileText("Brave", "Browser")
    }
}

@Composable
private fun VideosTile(modifier: Modifier) {
    val ctx = LocalContext.current
    Tile(modifier, onClick = { ctx.openInBrave("https://m.youtube.com") }) {
        TileIcon(Icons.Rounded.SmartDisplay, RED, true)
        TileText("Videos", "YouTube")
    }
}

@Composable
private fun TimerTile(vm: MainViewModel, s: Settings, modifier: Modifier) {
    val runningAtStart = s.timerEndAt > System.currentTimeMillis()
    val tick = rememberTicker(if (runningAtStart) 1000L else 0L)
    val running = s.timerEndAt > tick
    Tile(modifier, active = running, onClick = { vm.go(Screen.TOOLS) }) {
        TileIcon(Icons.Rounded.Timer, ORANGE, running)
        TileText(if (running) mmss(s.timerEndAt - tick) else "Timer", if (running) "Running" else "Off")
    }
}

@Composable
private fun ShortcutsTile(s: Settings, modifier: Modifier, onClick: () -> Unit) {
    Tile(modifier, onClick = onClick) {
        TileIcon(Icons.Rounded.Apps, BLUE, false)
        TileText("Shortcuts", "${s.sites.size + s.favApps.size} saved")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortcutsDialog(vm: MainViewModel, s: Settings, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shortcuts") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                vm.go(Screen.SETTINGS)
            }) { Text("Edit") }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Websites (open in Brave)", color = muted())
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.sites.forEach { site ->
                        Pill(site.name) {
                            ctx.openInBrave(site.url)
                            onDismiss()
                        }
                    }
                }
                if (s.favApps.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Apps", color = muted())
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.favApps.forEach { pkg ->
                            Pill(ctx.appLabel(pkg) ?: pkg) {
                                ctx.launchApp(pkg)
                                onDismiss()
                            }
                        }
                    }
                }
            }
        },
    )
}

// ------------------------------------------------------------------ full weather (tap the weather tile)

@Composable
fun WeatherScreen(vm: MainViewModel) {
    val w by vm.weather.collectAsStateWithLifecycle()
    Backdrop {
        Column(
            Modifier.widthIn(max = 820.dp).fillMaxSize().safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        ) {
            TopRow("Weather", onBack = { vm.go(Screen.DASHBOARD) })
            WeatherCard(vm, w)
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun RowScope.Stat(label: String, value: String) {
    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
        Text(label, fontSize = 12.sp, color = muted(0.55f), maxLines = 1)
        Text(value, fontSize = 17.sp, maxLines = 1)
    }
}

@Composable
private fun WeatherCard(vm: MainViewModel, w: Weather?) {
    val msg by vm.weatherMsg.collectAsStateWithLifecycle()
    Panel(title = w?.place?.takeIf { it.isNotBlank() } ?: "Weather", action = { Pill("Refresh") { vm.refreshWeather() } }) {
        if (w == null) {
            Text(msg ?: "Weather shows here once a city is chosen.", color = muted())
            Spacer(Modifier.height(10.dp))
            Pill("Choose city") { vm.go(Screen.SETTINGS) }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(skyOf(w.code), w.isDay, 58.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("${w.temp.roundToInt()}°", fontSize = 46.sp, fontWeight = FontWeight.Light, lineHeight = 48.sp)
                    Text(describe(w.code), color = muted(0.75f))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Stat("Feels like", "${w.feels.roundToInt()}°")
                Stat("Humidity", "${w.humidity}%")
                Stat("Wind", "${w.wind.roundToInt()} ${w.windUnit}")
                Stat("UV index", w.uv?.roundToInt()?.toString() ?: "–")
                Stat("Sunrise", w.sunrise?.toString() ?: "–")
                Stat("Sunset", w.sunset?.toString() ?: "–")
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                items(w.hours.take(24)) { h ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(h.time, fontSize = 13.sp, color = muted())
                        Spacer(Modifier.height(4.dp))
                        WeatherGlyph(skyOf(h.code), h.isDay, 24.dp)
                        Spacer(Modifier.height(4.dp))
                        Text("${h.temp.roundToInt()}°", fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val lo = w.days.minOfOrNull { it.min }?.takeIf { !it.isNaN() } ?: 0.0
            val hi = w.days.maxOfOrNull { it.max }?.takeIf { !it.isNaN() } ?: 1.0
            val span = (hi - lo).coerceAtLeast(1.0)
            w.days.forEachIndexed { i, d ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (i == 0) "Today" else d.date.dayOfWeek.getDisplayName(JTextStyle.SHORT, Locale.getDefault()),
                        modifier = Modifier.width(58.dp),
                    )
                    WeatherGlyph(skyOf(d.code), true, 22.dp)
                    Text(if (d.rain >= 20) "${d.rain}%" else "", fontSize = 12.sp, color = muted(), modifier = Modifier.width(44.dp).padding(start = 6.dp))
                    Text("${d.min.roundToInt()}°", color = muted(), modifier = Modifier.width(36.dp))
                    BoxWithConstraints(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(LocalContentColor.current.copy(alpha = 0.12f))) {
                        val start = ((d.min - lo) / span).toFloat().takeIf { !it.isNaN() }?.coerceIn(0f, 0.9f) ?: 0f
                        val len = ((d.max - d.min) / span).toFloat().takeIf { !it.isNaN() }?.coerceIn(0.05f, 1f - start) ?: 0.05f
                        Box(
                            Modifier.padding(start = maxWidth * start).width(maxWidth * len).fillMaxHeight()
                                .clip(CircleShape).background(LocalContentColor.current.copy(alpha = 0.8f)),
                        )
                    }
                    Text("${d.max.roundToInt()}°", modifier = Modifier.padding(start = 10.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            val updated = Instant.ofEpochMilli(w.fetchedAt).atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
            Text("Updated $updated" + (msg?.let { " · $it" } ?: "") + " · Open-Meteo", fontSize = 12.sp, color = muted(0.45f))
        }
    }
}
