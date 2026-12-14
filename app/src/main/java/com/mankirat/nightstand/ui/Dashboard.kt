package com.mankirat.nightstand.ui

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.Settings as Sys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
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
import androidx.compose.material.icons.rounded.Smartphone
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val ORANGE = Color(0xFFFF9F0A)
private val RED = Color(0xFFFF453A)
private val GREEN = Color(0xFF30D158)
private val BLUE = Color(0xFF0A84FF)
private val CARD = Color(0xFF1C1C1E)
private val CARD_HI = Color(0xFF2C2C2E)
private val GREY = Color(0xFF8E8E93)

private enum class W { ANALOG, DIGITAL, WORLD, WEATHER, MUSIC, CONTROLS, CALENDAR, BATTERY }

/**
 * StandBy, like an iPhone on its side on the charger: a black screen with two big widgets.
 * Swipe up or down on either side to change widget; swipe sideways for the full-screen clock.
 */
@Composable
fun DashboardScreen(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, act: MainActivity) {
    val live = when (s.liveMode) {
        "always" -> true
        "off" -> false
        else -> battery.charging
    }
    val outer = rememberPagerState(pageCount = { 2 })
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = outer, modifier = Modifier.fillMaxSize()) { page ->
                if (page == 0) WidgetsView(vm, s, now, battery, act, live) else ClockView(vm, s, now, live)
            }
            // two little dots at the bottom: which view you're on
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(2) { i ->
                    Box(Modifier.size(5.dp).clip(CircleShape).background(if (outer.currentPage == i) Color.White else Color.White.copy(alpha = 0.25f)))
                }
            }
        }
    }
}

@Composable
private fun WidgetsView(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, act: MainActivity, live: Boolean) {
    val on = s.widgets
    val left = remember(on) { buildList { add(W.ANALOG); add(W.DIGITAL); if ("world" in on) add(W.WORLD) } }
    val right = remember(on) {
        buildList {
            if ("weather" in on) add(W.WEATHER)
            if ("music" in on) add(W.MUSIC)
            add(W.CONTROLS)
            if ("calendar" in on) add(W.CALENDAR)
            if ("battery" in on) add(W.BATTERY)
        }
    }
    val leftState = rememberPagerState(pageCount = { left.size })
    val rightState = rememberPagerState(pageCount = { right.size })

    // Smart Stack: when music starts, the right side turns to Now Playing by itself.
    val m by vm.media.state.collectAsStateWithLifecycle()
    LaunchedEffect(m.playing) {
        val i = right.indexOf(W.MUSIC)
        if (m.playing && i >= 0 && rightState.currentPage != i) rightState.animateScrollToPage(i)
    }

    Row(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 10.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dots(leftState, left.size)
        Spacer(Modifier.width(8.dp))
        Stack(leftState, left, Modifier.weight(1f)) { w -> WidgetFor(w, vm, s, now, battery, act, live) }
        Spacer(Modifier.width(16.dp))
        Stack(rightState, right, Modifier.weight(1f)) { w -> WidgetFor(w, vm, s, now, battery, act, live) }
        Spacer(Modifier.width(8.dp))
        Dots(rightState, right.size)
    }
}

@Composable
private fun Stack(state: PagerState, items: List<W>, modifier: Modifier, content: @Composable (W) -> Unit) {
    VerticalPager(state = state, modifier = modifier.fillMaxHeight(), pageSpacing = 16.dp, key = { items[it].name }) { page ->
        content(items[page])
    }
}

@Composable
private fun Dots(state: PagerState, count: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(count) { i ->
            val c by animateColorAsState(if (state.currentPage == i) Color.White else Color.White.copy(alpha = 0.22f), label = "dot")
            Box(Modifier.size(5.dp).clip(CircleShape).background(c))
        }
    }
}

@Composable
private fun WidgetFor(w: W, vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, act: MainActivity, live: Boolean) {
    when (w) {
        W.ANALOG -> AnalogWidget(vm, s, now, live)
        W.DIGITAL -> DigitalWidget(vm, s, now)
        W.WORLD -> WorldWidget(s, now)
        W.WEATHER -> WeatherWidget(vm, s, now, live)
        W.MUSIC -> MusicWidget(vm, s)
        W.CONTROLS -> ControlsWidget(vm, s, act)
        W.CALENDAR -> CalendarWidget(vm, s)
        W.BATTERY -> BatteryWidget(battery)
    }
}

// ------------------------------------------------------------------ widget frame

@Composable
private fun Widget(
    onClick: (() -> Unit)? = null,
    color: Color = CARD,
    background: (@Composable BoxScope.() -> Unit)? = null,
    padding: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "press")
    val shape = RoundedCornerShape(38.dp)
    val mod = Modifier.fillMaxSize().graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    val inner: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            if (background != null) background()
            Box(Modifier.fillMaxSize().padding(padding), content = content)
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = mod, shape = shape, color = color, contentColor = Color.White, interactionSource = src) { inner() }
    } else {
        Surface(modifier = mod, shape = shape, color = color, contentColor = Color.White) { inner() }
    }
}

@Composable
private fun RoundBtn(size: Dp, icon: ImageVector, filled: Boolean = false, tint: Color? = null, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tint ?: if (filled) ink else ink.copy(alpha = 0.16f),
        contentColor = if (tint != null) Color.White else if (filled) (if (ink.luminance() > 0.5f) Color.Black else Color.White) else ink,
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(size * 0.5f)) }
    }
}

// ------------------------------------------------------------------ left stack

/** Apple-style analog clock. The orange second hand only sweeps while charging, to save battery. */
@Composable
private fun AnalogWidget(vm: MainViewModel, s: Settings, now: LocalDateTime, live: Boolean) {
    val tick = rememberTicker(if (live) 1000L else 0L)
    val t = if (live && tick > 0) LocalDateTime.now() else now
    val tm = rememberTextMeasurer()
    val w by vm.weather.collectAsStateWithLifecycle()
    Widget(color = Color(0xFF101012), padding = 14.dp) {
        Canvas(Modifier.fillMaxHeight().aspectRatio(1f).align(Alignment.Center)) {
            val r = size.minDimension / 2f
            val c = center
            drawCircle(Color(0xFF1E1E21), r)
            for (i in 0 until 60) {
                val a = (i * 6f - 90f) * PI.toFloat() / 180f
                val major = i % 5 == 0
                val r1 = r * (if (major) 0.86f else 0.9f)
                val r2 = r * 0.95f
                drawLine(
                    if (major) Color.White else GREY.copy(alpha = 0.6f),
                    Offset(c.x + cos(a) * r1, c.y + sin(a) * r1), Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
                    strokeWidth = if (major) r * 0.022f else r * 0.01f, cap = StrokeCap.Round,
                )
            }
            val style = TextStyle(color = Color.White, fontSize = (r * 0.17f).toSp(), fontFamily = Inter, fontWeight = FontWeight.Medium)
            for (n in 1..12) {
                val a = (n * 30f - 90f) * PI.toFloat() / 180f
                val l = tm.measure(n.toString(), style)
                val p = Offset(c.x + cos(a) * r * 0.7f, c.y + sin(a) * r * 0.7f)
                drawText(l, topLeft = Offset(p.x - l.size.width / 2f, p.y - l.size.height / 2f))
            }
            val label = tm.measure(
                (w?.place?.takeIf { it.isNotBlank() } ?: "").uppercase(),
                TextStyle(color = GREY, fontSize = (r * 0.09f).toSp(), fontFamily = Inter, fontWeight = FontWeight.SemiBold),
            )
            drawText(label, topLeft = Offset(c.x - label.size.width / 2f, c.y + r * 0.3f))
            fun hand(angleDeg: Float, len: Float, width: Float, color: Color, tail: Float = 0f) {
                val a = (angleDeg - 90f) * PI.toFloat() / 180f
                drawLine(
                    color,
                    Offset(c.x - cos(a) * r * tail, c.y - sin(a) * r * tail),
                    Offset(c.x + cos(a) * r * len, c.y + sin(a) * r * len),
                    strokeWidth = width, cap = StrokeCap.Round,
                )
            }
            val sec = t.second
            hand((t.hour % 12 + t.minute / 60f) * 30f, 0.5f, r * 0.065f, Color.White)
            hand((t.minute + sec / 60f) * 6f, 0.8f, r * 0.045f, Color.White)
            if (live) hand(sec * 6f, 0.88f, r * 0.016f, ORANGE, tail = 0.16f)
            drawCircle(if (live) ORANGE else Color.White, r * 0.045f, c)
            drawCircle(Color(0xFF1E1E21), r * 0.018f, c)
        }
    }
}

@Composable
private fun DigitalWidget(vm: MainViewModel, s: Settings, now: LocalDateTime) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val time = now.toLocalTime()
    Widget(onClick = { vm.go(Screen.ALARMS) }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())).uppercase(),
                color = RED, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1,
            )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val px = minOf(maxWidth.value / (if (s.use24h) 2.35f else 2.9f), 140f)
                val size = (px / LocalDensity.current.fontScale).sp
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(clockText(time, s.use24h), fontSize = size, lineHeight = size, fontWeight = FontWeight.Light, letterSpacing = (-2).sp, maxLines = 1, softWrap = false)
                    if (!s.use24h) Text(ampm(time), fontSize = size * 0.2f, fontWeight = FontWeight.SemiBold, color = GREY, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                }
            }
            Column {
                val wx = w
                if (wx != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeatherGlyph(skyOf(wx.code), wx.isDay, 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("${wx.temp.roundToInt()}°  ${describe(wx.code)}", fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
                val n = next
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Rounded.Alarm, null, Modifier.size(17.dp), tint = if (n != null) ORANGE else GREY)
                    Spacer(Modifier.width(6.dp))
                    Text(if (n != null) alarmWhen(n, s.use24h) else "No alarm", fontSize = 15.sp, color = GREY, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WorldWidget(s: Settings, now: LocalDateTime) {
    val here = now.atZone(ZoneId.systemDefault())
    Widget {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            Text("WORLD CLOCK", color = ORANGE, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            s.worldZones.take(4).mapNotNull { z -> runCatching { z to here.withZoneSameInstant(ZoneId.of(z)) }.getOrNull() }.forEach { (z, t) ->
                val diff = (t.offset.totalSeconds - here.offset.totalSeconds) / 3600f
                val day = when {
                    t.toLocalDate().isAfter(here.toLocalDate()) -> "Tomorrow"
                    t.toLocalDate().isBefore(here.toLocalDate()) -> "Yesterday"
                    else -> "Today"
                }
                val off = if (diff == 0f) "" else (if (diff > 0) ", +" else ", ") + (if (diff % 1f == 0f) diff.toInt().toString() else String.format(Locale.US, "%.1f", diff)) + "h"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(z.substringAfterLast('/').replace('_', ' '), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(day + off, fontSize = 13.sp, color = GREY)
                    }
                    Text(fmtHM(t.hour, t.minute, s.use24h), fontSize = 30.sp, fontWeight = FontWeight.Light)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ right stack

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

/** Like Apple's weather widget, but its sky is alive: drifting light, stars, rain or snow. */
@Composable
private fun WeatherWidget(vm: MainViewModel, s: Settings, now: LocalDateTime, live: Boolean) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val wx = w
    val sky = wx?.let { skyOf(it.code) }
    val phase = phaseOf(now.toLocalTime(), wx?.sunrise, wx?.sunset)
    val bg: @Composable BoxScope.() -> Unit = { LiveSky(sky, phase, light = false, animate = live, wallpaper = null, shade = false) }
    Widget(onClick = { vm.go(Screen.WEATHER) }, background = bg) {
        if (wx == null) {
            Column(Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.Rounded.WbSunny, null, Modifier.size(34.dp), tint = Color(0xFFFFCC00))
                Spacer(Modifier.height(8.dp))
                Text("Weather", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("Tap to choose your city", color = Color.White.copy(alpha = 0.7f))
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(wx.place.ifBlank { "Weather" }, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${wx.temp.roundToInt()}°", fontSize = 58.sp, lineHeight = 60.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        WeatherGlyph(skyOf(wx.code), wx.isDay, 30.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(describe(wx.code), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        wx.days.firstOrNull()?.let {
                            Text("H:${it.max.roundToInt()}°  L:${it.min.roundToInt()}°", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val n = (maxWidth.value / 50f).toInt().coerceIn(3, 7)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        wx.hours.take(n).forEachIndexed { i, h ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (i == 0) "Now" else hourLabel(h.time, s.use24h), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f))
                                Spacer(Modifier.height(6.dp))
                                WeatherGlyph(skyOf(h.code), h.isDay, 22.dp)
                                Spacer(Modifier.height(6.dp))
                                Text("${h.temp.roundToInt()}°", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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

/** Explains the taps Android needs before Nightstand may see what's playing. */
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
                Text(
                    "2. If the switch is grey or says \"Restricted setting\": tap App info, then the ⋮ menu (top right), " +
                        "then Allow restricted settings. Come back and do step 1 again.",
                    fontWeight = FontWeight.SemiBold,
                )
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
private fun MusicWidget(vm: MainViewModel, s: Settings) {
    val ctx = LocalContext.current
    val m by vm.media.state.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    var explain by remember { mutableStateOf(false) }
    val appPkg = m.pkg ?: s.musicPackage.ifBlank { null }
    val appName = remember(appPkg) { appPkg?.let { ctx.appLabel(it) } }
    val appIcon = remember(appPkg) { appPkg?.let { ctx.appIcon(it) } }
    val art = m.art
    val artImg = remember(art) { art?.asImageBitmap() }
    val bg: (@Composable BoxScope.() -> Unit)? = if (artImg == null) null else {
        {
            Image(
                artImg, null,
                Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(40.dp) else Modifier),
                contentScale = ContentScale.Crop,
                alpha = if (Build.VERSION.SDK_INT >= 31) 0.95f else 0.3f,
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        }
    }
    Widget(onClick = { if (appPkg == null || !ctx.launchApp(appPkg)) picking = true }, background = bg) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(84.dp).clip(RoundedCornerShape(16.dp)).background(CARD_HI),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        artImg != null -> Image(artImg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        appIcon != null -> Image(appIcon, null, Modifier.size(52.dp))
                        else -> Icon(Icons.Rounded.MusicNote, null, Modifier.size(36.dp), tint = Color(0xFFFF375F))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        m.title ?: if (m.access) "Not playing" else (appName ?: "Music"),
                        fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 22.sp,
                    )
                    val artist = m.artist
                    if (artist != null) Text(artist, fontSize = 15.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (appName != null) Text(appName, fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f), maxLines = 1)
                    if (!m.access) {
                        Surface(
                            onClick = { explain = true }, shape = RoundedCornerShape(50), color = BLUE, contentColor = Color.White,
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Text("Show song", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RoundBtn(54.dp, Icons.Rounded.SkipPrevious) { vm.media.prev() }
                RoundBtn(70.dp, if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, filled = true) { vm.media.playPause() }
                RoundBtn(54.dp, Icons.Rounded.SkipNext) { vm.media.next() }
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
private fun RowScope.Control(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        RoundBtn(50.dp, icon, tint = tint, onClick = onClick)
        Spacer(Modifier.height(5.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f), maxLines = 1, textAlign = TextAlign.Center)
    }
}

/** Everything else, as big round buttons: Brave, videos, shortcuts, alarms, timer and phone controls. */
@Composable
private fun ControlsWidget(vm: MainViewModel, s: Settings, act: MainActivity) {
    val ctx = LocalContext.current
    var shortcuts by remember { mutableStateOf(false) }
    val braveIcon = remember { ctx.appIcon(BRAVE) }
    Widget(padding = 14.dp) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { ctx.openBrave() }, shape = CircleShape, color = Color.Transparent, modifier = Modifier.size(50.dp)) {
                        if (braveIcon != null) Image(braveIcon, null, Modifier.fillMaxSize())
                        else Box(Modifier.fillMaxSize().background(ORANGE), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Language, null, tint = Color.White) }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text("Brave", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f))
                }
                Control(Icons.Rounded.SmartDisplay, "Videos", RED) { ctx.openInBrave("https://m.youtube.com") }
                Control(Icons.Rounded.Apps, "Shortcuts", BLUE) { shortcuts = true }
                Control(Icons.Rounded.NightsStay, "Bedside", Color(0xFF5E5CE6)) { vm.go(Screen.AMBIENT) }
            }
            Row(Modifier.fillMaxWidth()) {
                Control(Icons.Rounded.Alarm, "Alarms", ORANGE) { vm.go(Screen.ALARMS) }
                Control(Icons.Rounded.Timer, "Timer", ORANGE) { vm.go(Screen.TOOLS) }
                Control(Icons.Rounded.Wifi, "Wi-Fi", BLUE) {
                    ctx.openAction(if (Build.VERSION.SDK_INT >= 29) Sys.Panel.ACTION_WIFI else Sys.ACTION_WIFI_SETTINGS)
                }
                Control(Icons.Rounded.Bluetooth, "Bluetooth", BLUE) { ctx.openAction(Sys.ACTION_BLUETOOTH_SETTINGS) }
            }
            Row(Modifier.fillMaxWidth()) {
                Control(Icons.Rounded.Brightness6, "Brightness", CARD_HI) {
                    val steps = listOf(-1f, 0.15f, 0.4f, 0.75f, 1f)
                    val i = steps.indexOfFirst { abs(it - s.dashBrightness) < 0.01f }
                    vm.updateSettings { it.copy(dashBrightness = steps[(i + 1).mod(steps.size)]) }
                }
                Control(Icons.Rounded.WbSunny, "Weather", CARD_HI) { vm.go(Screen.WEATHER) }
                Control(Icons.Rounded.Settings, "Settings", CARD_HI) { vm.go(Screen.SETTINGS) }
                Control(Icons.Rounded.PowerSettingsNew, "Exit", CARD_HI) { act.exitToPhone() }
            }
        }
    }
    if (shortcuts) ShortcutsDialog(vm, s) { shortcuts = false }
}

private fun eventShort(e: CalEvent, h24: Boolean): String {
    val zone = if (e.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val z = Instant.ofEpochMilli(e.begin).atZone(zone)
    val today = LocalDate.now()
    val day = when (z.toLocalDate()) {
        today -> ""
        today.plusDays(1) -> "Tomorrow, "
        else -> z.format(DateTimeFormatter.ofPattern("EEE, ", Locale.getDefault()))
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

/** Apple's calendar widget: the day in red, the date big, and what's next. */
@Composable
private fun CalendarWidget(vm: MainViewModel, s: Settings) {
    val ctx = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) vm.refreshEvents()
    }
    val today = LocalDate.now()
    Widget(onClick = { if (!granted) ask.launch(Manifest.permission.READ_CALENDAR) else ctx.openCalendar() }) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(110.dp)) {
                Text(today.dayOfWeek.getDisplayName(JTextStyle.FULL, Locale.getDefault()).uppercase(), color = RED, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(today.dayOfMonth.toString(), fontSize = 64.sp, lineHeight = 66.sp, fontWeight = FontWeight.Light)
                Text(today.month.getDisplayName(JTextStyle.FULL, Locale.getDefault()), fontSize = 15.sp, color = GREY)
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    !granted -> Text("Tap to show your events here", fontSize = 16.sp, color = GREY)
                    events.isEmpty() -> Text("No events in the next 3 days", fontSize = 16.sp, color = GREY)
                    else -> events.take(4).forEach { e ->
                        Row {
                            Box(Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(if (e.color != 0) Color(e.color) else RED))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(e.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(eventShort(e, s.use24h), fontSize = 13.sp, color = GREY, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Apple's Batteries widget: one big ring. */
@Composable
private fun BatteryWidget(b: Battery) {
    val ctx = LocalContext.current
    val ring = if (b.level <= 20 && !b.charging) RED else GREEN
    Widget(onClick = { ctx.openAction(Intent.ACTION_POWER_USAGE_SUMMARY) }) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = size.minDimension * 0.08f
                    val tl = Offset(stroke / 2, stroke / 2)
                    val sz = Size(size.width - stroke, size.height - stroke)
                    drawArc(ring.copy(alpha = 0.22f), 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(stroke))
                    drawArc(ring, -90f, 360f * b.level / 100f, false, topLeft = tl, size = sz, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Icon(if (b.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Smartphone, null, Modifier.size(40.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text("${b.level}%", fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
            Text(if (b.charging) "Charging" else "On battery", fontSize = 14.sp, color = GREY)
        }
    }
}

// ------------------------------------------------------------------ view 2: full-screen clock over the live sky

@Composable
private fun ClockView(vm: MainViewModel, s: Settings, now: LocalDateTime, live: Boolean) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val wx = w
    val time = now.toLocalTime()
    Box(Modifier.fillMaxSize()) {
        LiveSky(wx?.let { skyOf(it.code) }, phaseOf(time, wx?.sunrise, wx?.sunset), light = false, animate = live, wallpaper = null, shade = false)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(24.dp)) {
            val big = (minOf(maxWidth.value * 0.3f, maxHeight.value * 0.62f) / LocalDensity.current.fontScale).sp
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())),
                    fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f),
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(clockText(time, s.use24h), fontSize = big, lineHeight = big, fontWeight = FontWeight.SemiBold, letterSpacing = (-4).sp, maxLines = 1, softWrap = false)
                    if (!s.use24h) Text(ampm(time), fontSize = big * 0.14f, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(start = 6.dp, bottom = 22.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (wx != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WeatherGlyph(skyOf(wx.code), wx.isDay, 20.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("${wx.temp.roundToInt()}°  ${describe(wx.code)}", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    next?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Alarm, null, Modifier.size(18.dp), tint = ORANGE)
                            Spacer(Modifier.width(6.dp))
                            Text(alarmWhen(it, s.use24h), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ shortcuts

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

// ------------------------------------------------------------------ full weather (tap the weather widget)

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
