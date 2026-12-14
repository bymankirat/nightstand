package com.mankirat.nightstand.ui

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.CalendarContract
import android.provider.Settings as Sys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.mankirat.nightstand.data.ACCENTS
import com.mankirat.nightstand.data.WALLPAPERS
import com.mankirat.nightstand.data.CalEvent
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.media.MediaListener
import com.mankirat.nightstand.weather.Sky
import com.mankirat.nightstand.weather.Weather
import com.mankirat.nightstand.weather.describe
import com.mankirat.nightstand.weather.skyOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val ORANGE = Color(0xFFFF9F0A)
private val RED = Color(0xFFFF453A)
private val GREEN = Color(0xFF30D158)
private val BLUE = Color(0xFF0A84FF)
private val INDIGO = Color(0xFF5E5CE6)
private val CARD = Color(0xFF1C1C1E)
private val CARD_HI = Color(0xFF2C2C2E)
private val GREY = Color(0xFF8E8E93)

private fun Color.shiftHue(deg: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    hsv[0] = (hsv[0] + deg + 360f) % 360f
    if (hsv[1] < 0.2f) hsv[1] = 0.6f // a white accent still gives Flow some colour
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** A clock for animations: ticks 25 times a second while [run] is true, else stands still. */
@Composable
private fun rememberMotion(run: Boolean): () -> Float {
    val owner = LocalLifecycleOwner.current
    var t by remember { mutableFloatStateOf((SystemClock.uptimeMillis() % 3_600_000L) / 1000f) }
    LaunchedEffect(run, owner) {
        if (!run) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                t = (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
                delay(40)
            }
        }
    }
    return { t }
}

// =====================================================================================
//  HomeView: full-screen faces you swipe through, like Apple HomeView / Apple Watch.
//  Pull down from the top for Control Center. Touch and hold a face to change its colour.
// =====================================================================================

@Composable
fun DashboardScreen(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, act: MainActivity) {
    val live = when (s.liveMode) {
        "always" -> true
        "off" -> false
        else -> battery.charging
    }
    val accent = Color(s.accent)
    val faces = s.faces.ifEmpty { listOf("modular") }
    val pager = rememberPagerState(initialPage = vm.facePage.coerceIn(0, faces.size - 1), pageCount = { faces.size })
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { vm.facePage = it } }
    val scope = rememberCoroutineScope()
    var control by remember { mutableStateOf(false) }
    var customize by remember { mutableStateOf<String?>(null) }
    val goTo: (String) -> Unit = { face ->
        val i = faces.indexOf(face)
        if (i >= 0) scope.launch { pager.animateScrollToPage(i) }
    }

    // When music starts playing, jump to Now Playing (like Apple's Smart Stack).
    val m by vm.media.state.collectAsStateWithLifecycle()
    LaunchedEffect(m.playing) {
        val cur = faces.getOrNull(pager.currentPage)
        if (m.playing && cur != "music" && cur != "modular") goTo("music")
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { faces[it] }) { page ->
                val face = faces[page]
                val on = live && pager.currentPage == page
                Box(Modifier.fillMaxSize().pointerInput(face) { detectTapGestures(onLongPress = { customize = face }) }) {
                    when (face) {
                        "modular" -> ModularFace(vm, s, now, battery, accent, on, goTo)
                        "flow" -> FlowFace(s, now, accent, on)
                        "analog" -> AnalogFace(vm, s, now, battery, accent, on)
                        "digital" -> DigitalFace(vm, s, now, accent, on)
                        "weather" -> WeatherFace(vm, s, now, on)
                        "calendar" -> CalendarFace(vm, s, now, accent, on)
                        "music" -> MusicFace(vm, s, on)
                        "home" -> HomeFace(vm, s, now, act, on)
                        "photos" -> PhotosFace(vm, s, now, on)
                    }
                }
            }
            // Pull-down handle for Control Center
            val src = remember { MutableInteractionSource() }
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth(0.4f).height(34.dp)
                    .pointerInput(Unit) { detectVerticalDragGestures { _, drag -> if (drag > 6f) control = true } }
                    .clickable(interactionSource = src, indication = null) { control = true },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(46.dp).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)))
            }
            // Face dots
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                faces.indices.forEach { i ->
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (pager.currentPage == i) Color.White else Color.White.copy(alpha = 0.25f)))
                }
            }
            AnimatedVisibility(
                visible = control,
                enter = fadeIn(tween(200)) + slideInVertically(tween(260)) { -it / 4 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 4 },
            ) {
                ControlCenter(vm, s, battery, act) { control = false }
            }
        }
    }
    customize?.let { f -> CustomizeDialog(vm, s, f) { customize = null } }
}

// ------------------------------------------------------------------ shared bits

@Composable
private fun pressScale(src: MutableInteractionSource): Float {
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "press")
    return scale
}

/** An Apple-style widget card: rounded, dark, shrinks when pressed. */
@Composable
private fun Card(
    modifier: Modifier,
    color: Color = CARD,
    radius: Dp = 30.dp,
    background: (@Composable BoxScope.() -> Unit)? = null,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val scale = pressScale(src)
    val shape = RoundedCornerShape(radius)
    val m = modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    val body: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            if (background != null) background()
            Box(Modifier.fillMaxSize().padding(padding), content = content)
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = m, shape = shape, color = color, contentColor = Color.White, interactionSource = src) { body() }
    } else {
        Surface(modifier = m, shape = shape, color = color, contentColor = Color.White) { body() }
    }
}

@Composable
private fun RoundBtn(size: Dp, icon: ImageVector, filled: Boolean = false, tint: Color? = null, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    val src = remember { MutableInteractionSource() }
    val scale = pressScale(src)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tint ?: if (filled) ink else ink.copy(alpha = 0.16f),
        contentColor = if (tint != null) Color.White else if (filled) (if (ink.luminance() > 0.5f) Color.Black else Color.White) else ink,
        modifier = Modifier.size(size).graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        interactionSource = src,
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(size * 0.5f)) }
    }
}

@Composable
private fun FacePadding(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(horizontal = 28.dp, vertical = 22.dp), content = content)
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

private fun weatherTint(w: Weather): List<Color> {
    val sky = skyOf(w.code)
    val wet = sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM
    val grey = sky == Sky.CLOUDY || sky == Sky.FOG
    return when {
        !w.isDay && (wet || grey) -> listOf(Color(0xFF1E2740), Color(0xFF3A4560))
        !w.isDay -> listOf(Color(0xFF0B1638), Color(0xFF283A78))
        wet -> listOf(Color(0xFF3A4A5E), Color(0xFF5A6C82))
        grey -> listOf(Color(0xFF55626F), Color(0xFF8592A2))
        sky == Sky.SNOW -> listOf(Color(0xFF7D93AE), Color(0xFFAFC1D6))
        else -> listOf(Color(0xFF2D7FE0), Color(0xFF64B1F2))
    }
}

@Composable
private fun TimeText(s: Settings, now: LocalDateTime, size: TextUnit, weight: FontWeight, color: Color = Color.White) {
    val t = now.toLocalTime()
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            clockText(t, s.use24h), fontSize = size, lineHeight = size * 1.02f, fontWeight = weight,
            letterSpacing = (-0.035f * size.value).sp, color = color, maxLines = 1, softWrap = false,
            style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 18f)),
        )
        if (!s.use24h) {
            Text(ampm(t), fontSize = size * 0.2f, fontWeight = FontWeight.SemiBold, color = color.copy(alpha = 0.7f), modifier = Modifier.padding(start = 6.dp, bottom = (size.value * 0.12f).dp))
        }
    }
}

/** The chosen wallpaper (landscape, aurora, photos or black), with a light shade for legible text. */
@Composable
private fun FaceBackground(vm: MainViewModel, s: Settings, now: LocalDateTime, live: Boolean, shade: Float = 0.15f) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val wx = w
    Wallpaper(s.wallpaperStyle, wx?.let { skyOf(it.code) }, now.toLocalTime(), wx?.sunrise, wx?.sunset, live, s.photos)
    if (shade > 0f && s.wallpaperStyle != "black") {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = shade + 0.15f), Color.Black.copy(alpha = shade * 0.5f), Color.Black.copy(alpha = shade + 0.1f)))))
    }
}

/** Frosted glass for widgets that sit on a wallpaper. */
private val GLASS = Color(0xFF16161A).copy(alpha = 0.55f)

// ================================================================== 1. Modular

@Composable
private fun ModularFace(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, accent: Color, live: Boolean, goTo: (String) -> Unit) {
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    FaceBackground(vm, s, now, live)
    FacePadding {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val gap = 14.dp
            val sq = minOf((maxWidth - gap * 3) / 4, maxHeight * 0.6f)
            val timeSize = ((maxHeight - sq).value * 0.62f / LocalDensity.current.fontScale).coerceIn(40f, 130f).sp
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())).uppercase(),
                            color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp,
                        )
                        TimeText(s, now, timeSize, FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 12.dp)) {
                        next?.let {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Alarm, null, Modifier.size(18.dp), tint = ORANGE)
                                Spacer(Modifier.width(6.dp))
                                Text(alarmWhen(it, s.use24h), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            if (battery.charging) Icon(Icons.Rounded.BatteryChargingFull, null, Modifier.size(18.dp), tint = GREEN)
                            Text("${battery.level}%", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    WeatherSquare(vm, Modifier.size(sq)) { goTo("weather") }
                    MusicSquare(vm, s, Modifier.size(sq)) { goTo("music") }
                    CalendarSquare(vm, s, accent, Modifier.size(sq)) { goTo("calendar") }
                    AlarmSquare(vm, s, Modifier.size(sq))
                }
            }
        }
    }
}

@Composable
private fun WeatherSquare(vm: MainViewModel, modifier: Modifier, onClick: () -> Unit) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val wx = w
    val bg: @Composable BoxScope.() -> Unit = {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient((wx?.let { weatherTint(it) } ?: listOf(Color(0xFF2D7FE0), Color(0xFF64B1F2))).map { it.copy(alpha = 0.88f) })))
    }
    Card(modifier, background = bg, onClick = onClick) {
        if (wx == null) {
            Column {
                Icon(Icons.Rounded.WbSunny, null, Modifier.size(28.dp), tint = Color(0xFFFFD60A))
                Text("Weather", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(wx.place.ifBlank { "Weather" }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${wx.temp.roundToInt()}°", fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.Light)
                }
                Column {
                    WeatherGlyph(skyOf(wx.code), wx.isDay, 20.dp)
                    Text(describe(wx.code), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    wx.days.firstOrNull()?.let { Text("H:${it.max.roundToInt()}° L:${it.min.roundToInt()}°", fontSize = 13.sp, fontWeight = FontWeight.Medium) }
                }
            }
        }
    }
}

@Composable
private fun MusicSquare(vm: MainViewModel, s: Settings, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val m by vm.media.state.collectAsStateWithLifecycle()
    val art = m.art
    val img = remember(art) { art?.asImageBitmap() }
    val appPkg = m.pkg ?: s.musicPackage.ifBlank { null }
    val appName = remember(appPkg) { appPkg?.let { ctx.appLabel(it) } }
    val appIcon = remember(appPkg) { appPkg?.let { ctx.appIcon(it) } }
    val iconCols = remember(appIcon) { artColors(appIcon?.asAndroidBitmap()) }
    val bg: @Composable BoxScope.() -> Unit = {
        if (img != null) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))))
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(iconCols.take(2))))
        }
    }
    Card(modifier, background = bg, onClick = onClick) {
        if (img == null) {
            if (appIcon != null) Image(appIcon, null, Modifier.size(34.dp)) else Icon(Icons.Rounded.MusicNote, null, Modifier.size(30.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(end = 44.dp)) {
            Text(m.title ?: (appName ?: "Music"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
            Text(m.artist ?: if (m.playing) "Playing" else "Not playing", fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.align(Alignment.BottomEnd)) {
            RoundBtn(38.dp, if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, filled = true) { vm.media.playPause() }
        }
    }
}

@Composable
private fun CalendarSquare(vm: MainViewModel, s: Settings, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val events by vm.events.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    Card(modifier, color = GLASS, onClick = onClick) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(today.dayOfWeek.getDisplayName(JTextStyle.FULL, Locale.getDefault()).uppercase(), color = RED, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(today.dayOfMonth.toString(), fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.Light)
            }
            val e = events.firstOrNull()
            if (e == null) {
                Text("No events", fontSize = 14.sp, color = GREY)
            } else {
                Row {
                    Box(Modifier.width(3.dp).height(34.dp).clip(RoundedCornerShape(2.dp)).background(if (e.color != 0) Color(e.color) else accent))
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text(e.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(eventShort(e, s.use24h), fontSize = 12.sp, color = GREY, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmSquare(vm: MainViewModel, s: Settings, modifier: Modifier) {
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val n = next
    Card(modifier, color = GLASS, onClick = { vm.go(Screen.ALARMS) }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(if (n != null) ORANGE else CARD_HI), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Alarm, null, Modifier.size(20.dp))
            }
            Column {
                Text("ALARM", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ORANGE)
                if (n == null) {
                    Text("Off", fontSize = 26.sp, fontWeight = FontWeight.Light)
                } else {
                    val z = Instant.ofEpochMilli(n).atZone(ZoneId.systemDefault())
                    Text(fmtHM(z.hour, z.minute, s.use24h), fontSize = 26.sp, fontWeight = FontWeight.Light, maxLines = 1)
                    Text(alarmWhen(n, s.use24h).substringBefore(' '), fontSize = 13.sp, color = GREY)
                }
            }
        }
    }
}

// ================================================================== 2. Flow

/**
 * Flow: luminous colours that drift and mix. Touch and hold and the light gathers
 * around your finger. Moves while charging; on battery it wakes for a few seconds after a touch.
 */
@Composable
private fun FlowFace(s: Settings, now: LocalDateTime, accent: Color, live: Boolean) {
    var touch by remember { mutableStateOf<Offset?>(null) }
    var touchedAt by remember { mutableLongStateOf(0L) }
    var awake by remember { mutableStateOf(false) }
    LaunchedEffect(touchedAt) {
        if (touchedAt > 0) {
            awake = true
            delay(6000)
            awake = false
        }
    }
    val time = rememberMotion(live || awake)
    val palette = remember(accent) {
        listOf(accent, accent.shiftHue(40f), accent.shiftHue(-50f), accent.shiftHue(110f), accent.shiftHue(-140f), accent.shiftHue(180f))
    }
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures(onPress = { p ->
                touch = p
                touchedAt = System.currentTimeMillis()
                tryAwaitRelease()
                touch = null
            })
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = time()
            val big = maxOf(size.width, size.height)
            val pull = touch
            palette.forEachIndexed { i, c ->
                val p = i * 1.37f
                var x = size.width * (0.5f + 0.38f * sin(t * (0.11f + i * 0.017f) + p))
                var y = size.height * (0.5f + 0.36f * cos(t * (0.09f + i * 0.021f) + p * 1.7f))
                if (pull != null) {
                    x += (pull.x - x) * 0.45f
                    y += (pull.y - y) * 0.45f
                }
                val r = big * (0.32f + 0.08f * sin(t * 0.3f + p))
                drawCircle(
                    Brush.radialGradient(listOf(c.copy(alpha = 0.85f), c.copy(alpha = 0f)), center = Offset(x, y), radius = r),
                    radius = r, center = Offset(x, y), blendMode = BlendMode.Screen,
                )
            }
            if (pull != null) {
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)), center = pull, radius = big * 0.12f),
                    radius = big * 0.12f, center = pull, blendMode = BlendMode.Screen,
                )
            }
        }
        FacePadding {
            Column(Modifier.align(Alignment.TopStart)) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())),
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f),
                )
                TimeText(s, now, 96.sp, FontWeight.SemiBold)
            }
        }
    }
}

// ================================================================== 3. Analog

@Composable
private fun AnalogDial(now: LocalDateTime, live: Boolean, accent: Color, label: String, modifier: Modifier) {
    val tick = rememberTicker(if (live) 1000L else 0L)
    val t = if (live && tick > 0) LocalDateTime.now() else now
    val tm = rememberTextMeasurer()
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = center
        drawCircle(Color(0xFF141416).copy(alpha = 0.82f), r)
        for (i in 0 until 60) {
            val a = (i * 6f - 90f) * PI.toFloat() / 180f
            val major = i % 5 == 0
            val r1 = r * (if (major) 0.87f else 0.91f)
            val r2 = r * 0.96f
            drawLine(
                if (major) Color.White else GREY.copy(alpha = 0.55f),
                Offset(c.x + cos(a) * r1, c.y + sin(a) * r1), Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
                strokeWidth = if (major) r * 0.02f else r * 0.008f, cap = StrokeCap.Round,
            )
        }
        val style = TextStyle(color = Color.White, fontSize = (r * 0.16f).toSp(), fontFamily = Inter, fontWeight = FontWeight.Medium)
        for (n in 1..12) {
            val a = (n * 30f - 90f) * PI.toFloat() / 180f
            val l = tm.measure(n.toString(), style)
            val p = Offset(c.x + cos(a) * r * 0.72f, c.y + sin(a) * r * 0.72f)
            drawText(l, topLeft = Offset(p.x - l.size.width / 2f, p.y - l.size.height / 2f))
        }
        if (label.isNotBlank()) {
            val l = tm.measure(label.uppercase(), TextStyle(color = accent, fontSize = (r * 0.085f).toSp(), fontFamily = Inter, fontWeight = FontWeight.Bold))
            drawText(l, topLeft = Offset(c.x - l.size.width / 2f, c.y + r * 0.3f))
        }
        fun hand(deg: Float, len: Float, width: Float, color: Color, tail: Float = 0f) {
            val a = (deg - 90f) * PI.toFloat() / 180f
            drawLine(color, Offset(c.x - cos(a) * r * tail, c.y - sin(a) * r * tail), Offset(c.x + cos(a) * r * len, c.y + sin(a) * r * len), strokeWidth = width, cap = StrokeCap.Round)
        }
        hand((t.hour % 12 + t.minute / 60f) * 30f, 0.5f, r * 0.06f, Color.White)
        hand((t.minute + t.second / 60f) * 6f, 0.82f, r * 0.04f, Color.White)
        if (live) hand(t.second * 6f, 0.9f, r * 0.014f, accent, tail = 0.16f)
        drawCircle(if (live) accent else Color.White, r * 0.04f, c)
        drawCircle(Color(0xFF141416), r * 0.015f, c)
    }
}

@Composable
private fun AnalogFace(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, accent: Color, live: Boolean) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    FaceBackground(vm, s, now, live, shade = 0.3f)
    FacePadding {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            AnalogDial(now, live, accent, w?.place ?: "", Modifier.fillMaxHeight().aspectRatio(1f))
            Spacer(Modifier.width(36.dp))
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Complication(accent, now.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).uppercase(), now.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault())))
                w?.let { Complication(accent, "WEATHER", "${it.temp.roundToInt()}°  ${describe(it.code)}") }
                Complication(accent, "ALARM", next?.let { alarmWhen(it, s.use24h) } ?: "Off")
                Complication(accent, "BATTERY", "${battery.level}%" + if (battery.charging) "  charging" else "")
            }
        }
    }
}

@Composable
private fun Complication(accent: Color, label: String, value: String) {
    Column {
        Text(label, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ================================================================== 4. Digital

@Composable
private fun DigitalFace(vm: MainViewModel, s: Settings, now: LocalDateTime, accent: Color, live: Boolean) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    FaceBackground(vm, s, now, live, shade = 0.2f)
    FacePadding {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val big = (minOf(maxWidth.value * (if (s.use24h) 0.33f else 0.28f), maxHeight.value * 0.72f) / LocalDensity.current.fontScale).sp
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = accent)
                TimeText(s, now, big, FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                    w?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WeatherGlyph(skyOf(it.code), it.isDay, 20.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("${it.temp.roundToInt()}°  ${describe(it.code)}", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    next?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Alarm, null, Modifier.size(19.dp), tint = ORANGE)
                            Spacer(Modifier.width(6.dp))
                            Text(alarmWhen(it, s.use24h), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                }
            }
        }
    }
}

// ================================================================== 5. Weather

@Composable
private fun WeatherFace(vm: MainViewModel, s: Settings, now: LocalDateTime, live: Boolean) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val wx = w
    Box(Modifier.fillMaxSize()) {
        LiveSky(wx?.let { skyOf(it.code) }, phaseOf(now.toLocalTime(), wx?.sunrise, wx?.sunset), light = false, animate = live, wallpaper = null, shade = false)
        FacePadding {
            if (wx == null) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Weather", fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Pill("Choose your city") { vm.go(Screen.SETTINGS) }
                }
            } else {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(0.42f)) {
                        Text(wx.place.ifBlank { "Weather" }, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${wx.temp.roundToInt()}°", fontSize = 104.sp, lineHeight = 106.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-4).sp)
                        Text(describe(wx.code), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        wx.days.firstOrNull()?.let { Text("H:${it.max.roundToInt()}°  L:${it.min.roundToInt()}°", fontSize = 20.sp, fontWeight = FontWeight.Medium) }
                    }
                    Surface(
                        onClick = { vm.go(Screen.WEATHER) },
                        modifier = Modifier.weight(0.58f).fillMaxHeight(),
                        shape = RoundedCornerShape(26.dp),
                        color = Color.Black.copy(alpha = 0.22f),
                        contentColor = Color.White,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                wx.hours.take(6).forEachIndexed { i, h ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(if (i == 0) "Now" else hourLabel(h.time, s.use24h), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.height(5.dp))
                                        WeatherGlyph(skyOf(h.code), h.isDay, 22.dp)
                                        Spacer(Modifier.height(5.dp))
                                        Text("${h.temp.roundToInt()}°", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.2f)))
                            val lo = wx.days.minOfOrNull { it.min }?.takeIf { !it.isNaN() } ?: 0.0
                            val hi = wx.days.maxOfOrNull { it.max }?.takeIf { !it.isNaN() } ?: 1.0
                            val span = (hi - lo).coerceAtLeast(1.0)
                            wx.days.take(5).forEachIndexed { i, d ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (i == 0) "Today" else d.date.dayOfWeek.getDisplayName(JTextStyle.SHORT, Locale.getDefault()),
                                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(56.dp),
                                    )
                                    WeatherGlyph(skyOf(d.code), true, 18.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("${d.min.roundToInt()}°", fontSize = 15.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.width(34.dp))
                                    BoxWithConstraints(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
                                        val st = ((d.min - lo) / span).toFloat().takeIf { !it.isNaN() }?.coerceIn(0f, 0.9f) ?: 0f
                                        val ln = ((d.max - d.min) / span).toFloat().takeIf { !it.isNaN() }?.coerceIn(0.05f, 1f - st) ?: 0.05f
                                        Box(
                                            Modifier.padding(start = maxWidth * st).width(maxWidth * ln).fillMaxHeight().clip(CircleShape)
                                                .background(Brush.horizontalGradient(listOf(Color(0xFF64D2FF), Color(0xFFFFD60A)))),
                                        )
                                    }
                                    Text("${d.max.roundToInt()}°", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================== 6. Calendar

@Composable
private fun CalendarFace(vm: MainViewModel, s: Settings, now: LocalDateTime, accent: Color, live: Boolean) {
    val ctx = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) vm.refreshEvents()
    }
    val today = now.toLocalDate()
    FaceBackground(vm, s, now, live, shade = 0.45f)
    FacePadding {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Text(today.month.getDisplayName(JTextStyle.FULL, Locale.getDefault()).uppercase(), color = RED, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Spacer(Modifier.height(8.dp))
                val lead = today.withDayOfMonth(1).dayOfWeek.value - 1
                val days = today.lengthOfMonth()
                val rows = (lead + days + 6) / 7
                Row(Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                        Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = GREY)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
                    for (r in 0 until rows) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            for (c in 0 until 7) {
                                val d = r * 7 + c - lead + 1
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    if (d in 1..days) {
                                        val isToday = d == today.dayOfMonth
                                        Box(
                                            Modifier.size(32.dp).clip(CircleShape).background(if (isToday) RED else Color.Transparent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                d.toString(), fontSize = 16.sp,
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = if (c >= 5 && !isToday) GREY else Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Card(Modifier.weight(1f).fillMaxHeight(), color = GLASS, onClick = { if (!granted) ask.launch(Manifest.permission.READ_CALENDAR) else ctx.openCalendar() }) {
                Column(Modifier.fillMaxSize()) {
                    Text(today.dayOfWeek.getDisplayName(JTextStyle.FULL, Locale.getDefault()).uppercase(), color = RED, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(today.dayOfMonth.toString(), fontSize = 54.sp, lineHeight = 56.sp, fontWeight = FontWeight.Light)
                    Spacer(Modifier.height(6.dp))
                    when {
                        !granted -> Text("Tap to show your events", fontSize = 17.sp, color = GREY)
                        events.isEmpty() -> Text("No events in the next 3 days", fontSize = 17.sp, color = GREY)
                        else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            events.take(4).forEach { e ->
                                Row {
                                    Box(Modifier.width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(if (e.color != 0) Color(e.color) else accent))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(e.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(eventShort(e, s.use24h), fontSize = 13.sp, color = GREY, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun eventShort(e: CalEvent, h24: Boolean): String {
    val zone = if (e.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val z = Instant.ofEpochMilli(e.begin).atZone(zone)
    val today = LocalDate.now()
    val day = when (z.toLocalDate()) {
        today -> "Today, "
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

// ================================================================== 7. Now Playing

private fun songTime(ms: Long): String {
    val t = (ms / 1000).coerceAtLeast(0)
    return "${t / 60}:${(t % 60).toString().padStart(2, '0')}"
}

private fun Context.openMediaOutput(pkg: String?) {
    try {
        startActivity(
            Intent("com.android.settings.panel.action.MEDIA_OUTPUT")
                .putExtra("com.android.settings.panel.extra.PACKAGE_NAME", pkg ?: packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: Exception) {
        openAction(Sys.ACTION_BLUETOOTH_SETTINGS)
    }
}

/** A plain white button glyph, like Apple Music's controls, that dips when pressed. */
@Composable
private fun GlyphBtn(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val scale = pressScale(src)
    Box(
        Modifier.size(size * 1.35f).graphicsLayer {
            scaleX = scale
            scaleY = scale
        }.clip(CircleShape).clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(size), tint = Color.White)
    }
}

/** Apple Music-style Now Playing: artwork, flowing colours from the cover, progress and controls. */
@Composable
private fun MusicFace(vm: MainViewModel, s: Settings, live: Boolean) {
    val ctx = LocalContext.current
    val m by vm.media.state.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    var explain by remember { mutableStateOf(false) }
    val appPkg = m.pkg ?: s.musicPackage.ifBlank { null }
    val appName = remember(appPkg) { appPkg?.let { ctx.appLabel(it) } }
    val appIcon = remember(appPkg) { appPkg?.let { ctx.appIcon(it) } }
    val art = m.art
    val img = remember(art) { art?.asImageBitmap() }
    val cols = remember(art, appIcon) { artColors(art ?: appIcon?.asAndroidBitmap()) }
    val tick = rememberTicker(if (m.playing && m.duration > 0) 500L else 0L)
    val artScale by animateFloatAsState(if (m.playing || !m.connected) 1f else 0.84f, spring(dampingRatio = 0.7f, stiffness = 250f), label = "art")
    val openApp = { if (appPkg == null || !ctx.launchApp(appPkg)) picking = true }

    Box(Modifier.fillMaxSize()) {
        ArtFlow(cols, animate = live && m.playing)
        FacePadding {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.fillMaxHeight(0.9f).aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        }
                        .shadow(36.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(cols))
                        .clickable { openApp() },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        img != null -> Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        appIcon != null -> Image(appIcon, null, Modifier.fillMaxSize(0.42f))
                        else -> Icon(Icons.Rounded.MusicNote, null, Modifier.size(72.dp), tint = Color.White)
                    }
                }
                Spacer(Modifier.width(36.dp))
                Column(Modifier.weight(1f)) {
                    if (!m.connected) {
                        Surface(onClick = { explain = true }, shape = RoundedCornerShape(18.dp), color = Color.Black.copy(alpha = 0.3f), contentColor = Color.White) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("See the song, cover and progress", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text("One-time Android permission", fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f))
                                }
                                Surface(shape = RoundedCornerShape(50), color = Color.White, contentColor = Color.Black) {
                                    Text("Connect", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Text(
                        m.title ?: appName ?: "Not playing",
                        fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                        maxLines = if (m.connected) 2 else 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        m.artist ?: if (m.connected) (appName ?: "") else "Press play to start",
                        fontSize = 20.sp, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (m.duration > 0) {
                        Spacer(Modifier.height(16.dp))
                        val pos = if (tick >= 0) m.positionNow() else m.position
                        val frac = (pos.toFloat() / m.duration).coerceIn(0f, 1f)
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().height(22.dp).pointerInput(m.duration) {
                                detectTapGestures { o -> vm.media.seekTo((o.x / size.width * m.duration).toLong()) }
                            },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
                            Box(Modifier.width(maxWidth * frac).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)))
                        }
                        Row(Modifier.fillMaxWidth()) {
                            Text(songTime(pos), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.6f))
                            Spacer(Modifier.weight(1f))
                            Text("-" + songTime(m.duration - pos), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.6f))
                        }
                    } else {
                        Spacer(Modifier.height(16.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth().widthIn(max = 420.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        GlyphBtn(Icons.Rounded.SkipPrevious, 46.dp) { vm.media.prev() }
                        GlyphBtn(if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 64.dp) { vm.media.playPause() }
                        GlyphBtn(Icons.Rounded.SkipNext, 46.dp) { vm.media.next() }
                    }
                    VolumeRow()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(onClick = { ctx.openMediaOutput(appPkg) }, shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.16f), contentColor = Color.White) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speaker, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Output", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(onClick = openApp, shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.16f), contentColor = Color.White) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (appIcon != null) Image(appIcon, null, Modifier.size(18.dp)) else Icon(Icons.Rounded.MusicNote, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(appName?.let { "Open $it" } ?: "Choose app", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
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
private fun VolumeRow() {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(AudioManager::class.java) }
    val max = remember { am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15 }
    var vol by remember { mutableFloatStateOf((am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).toFloat() / max) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(max = 420.dp)) {
        Icon(Icons.Rounded.VolumeUp, null, Modifier.size(20.dp), tint = Color.White.copy(alpha = 0.7f))
        Spacer(Modifier.width(8.dp))
        Slider(
            value = vol,
            onValueChange = {
                vol = it
                am?.setStreamVolume(AudioManager.STREAM_MUSIC, (it * max).roundToInt(), 0)
            },
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
        )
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

@Composable
private fun SongInfoDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Show what's playing") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Your music app didn't let Nightstand connect directly, so Android needs you to allow song info once.")
                Spacer(Modifier.height(12.dp))
                Text("1. Tap Open settings and switch Nightstand on.", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "2. On Samsung, if it says \"Restricted setting\": tap App info, then ⋮ (top right), then Allow restricted settings. Then do step 1 again.",
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(12.dp))
                Text("Nightstand only reads what's playing. It doesn't read or keep your notifications.", color = muted())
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

// ================================================================== 8. Home (controls)

private class HomeTile(
    val icon: ImageVector,
    val name: String,
    val status: String,
    val tint: Color,
    val on: Boolean,
    val img: ImageBitmap? = null,
    val action: () -> Unit,
)

/** Apple Home style: rounded tiles; tiles that are "on" glow white. */
@Composable
private fun HomeFace(vm: MainViewModel, s: Settings, now: LocalDateTime, act: MainActivity, live: Boolean) {
    val ctx = LocalContext.current
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val m by vm.media.state.collectAsStateWithLifecycle()
    val w by vm.weather.collectAsStateWithLifecycle()
    var shortcuts by remember { mutableStateOf(false) }
    val braveIcon = remember { ctx.appIcon(BRAVE) }
    val musicPkg = s.musicPackage.ifBlank { null }
    val musicName = remember(musicPkg) { musicPkg?.let { ctx.appLabel(it) } }
    val running = s.timerEndAt > System.currentTimeMillis()
    val tiles = listOf(
        HomeTile(Icons.Rounded.Language, "Brave", "Browser", ORANGE, false, braveIcon) { ctx.openBrave() },
        HomeTile(Icons.Rounded.SmartDisplay, "Videos", "YouTube", RED, false) { ctx.openInBrave("https://m.youtube.com") },
        HomeTile(Icons.Rounded.MusicNote, musicName ?: "Music", if (m.playing) "Playing" else "Paused", Color(0xFFFF375F), m.playing) {
            if (musicPkg == null || !ctx.launchApp(musicPkg)) vm.go(Screen.SETTINGS)
        },
        HomeTile(Icons.Rounded.Apps, "Shortcuts", "${s.sites.size + s.favApps.size} saved", BLUE, false) { shortcuts = true },
        HomeTile(Icons.Rounded.NightsStay, "Bedside", "Night clock", INDIGO, false) { vm.go(Screen.AMBIENT) },
        HomeTile(Icons.Rounded.Alarm, "Alarm", next?.let { alarmWhen(it, s.use24h) } ?: "Off", ORANGE, next != null) { vm.go(Screen.ALARMS) },
        HomeTile(Icons.Rounded.Timer, "Timer", if (running) "Running" else "Off", ORANGE, running) { vm.go(Screen.TOOLS) },
        HomeTile(Icons.Rounded.Wifi, "Wi-Fi", "Settings", BLUE, false) {
            ctx.openAction(if (Build.VERSION.SDK_INT >= 29) Sys.Panel.ACTION_WIFI else Sys.ACTION_WIFI_SETTINGS)
        },
        HomeTile(Icons.Rounded.Bluetooth, "Bluetooth", "Settings", BLUE, false) { ctx.openAction(Sys.ACTION_BLUETOOTH_SETTINGS) },
        HomeTile(Icons.Rounded.Settings, "Settings", "Nightstand", GREY, false) { vm.go(Screen.SETTINGS) },
    )
    Box(Modifier.fillMaxSize()) {
        FaceBackground(vm, s, now, live, shade = 0.3f)
        FacePadding {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Home", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    val t = now.toLocalTime()
                    Text(
                        clockText(t, s.use24h) + (if (s.use24h) "" else " " + ampm(t)) + (w?.let { "  ·  ${it.temp.roundToInt()}° ${describe(it.code)}" } ?: ""),
                        fontSize = 17.sp, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    tiles.chunked(5).forEach { row ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { t -> HomeTileView(t, Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            }
        }
    }
    if (shortcuts) ShortcutsDialog(vm, s) { shortcuts = false }
}

@Composable
private fun HomeTileView(t: HomeTile, modifier: Modifier) {
    Card(modifier, color = if (t.on) Color.White.copy(alpha = 0.95f) else GLASS, radius = 24.dp, padding = 13.dp, onClick = t.action) {
        val ink = if (t.on) Color(0xFF111216) else Color.White
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            if (t.img != null) {
                Image(t.img, null, Modifier.size(36.dp))
            } else {
                Box(Modifier.size(36.dp).clip(CircleShape).background(if (t.on) t.tint else Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(t.icon, null, Modifier.size(20.dp), tint = if (t.on) Color.White else t.tint)
                }
            }
            Column {
                Text(t.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t.status, fontSize = 13.sp, color = ink.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ================================================================== 9. Photos

@Composable
private fun PhotosFace(vm: MainViewModel, s: Settings, now: LocalDateTime, live: Boolean) {
    val ctx = LocalContext.current
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(s.photos) {
        while (s.photos.size > 1) {
            delay(30_000)
            index = (index + 1) % s.photos.size
        }
    }
    val uri = s.photos.getOrNull(index % maxOf(1, s.photos.size))
    val photo by produceState<ImageBitmap?>(null, uri) {
        value = if (uri == null) null else withContext(Dispatchers.IO) { loadBitmap(ctx, Uri.parse(uri), 1800) }
    }
    val time = rememberMotion(live)
    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = photo, animationSpec = tween(1200), label = "photo") { p ->
            if (p != null) {
                Image(
                    p, null,
                    Modifier.fillMaxSize().graphicsLayer {
                        val t = time()
                        scaleX = 1.06f + 0.04f * sin(t * 0.05f)
                        scaleY = scaleX
                    },
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.fillMaxSize().background(CARD))
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.55f)))))
        FacePadding {
            if (s.photos.isEmpty()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Your photos, as a picture frame", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Pill("Choose photos in Settings", selected = true) { vm.go(Screen.SETTINGS) }
                }
            }
            Column(Modifier.align(Alignment.BottomStart).padding(bottom = 6.dp)) {
                TimeText(s, now, 64.sp, FontWeight.SemiBold)
                Text(dateText(now.toLocalDate()), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}

// ================================================================== Control Center & customise

@Composable
private fun ControlCenter(vm: MainViewModel, s: Settings, battery: Battery, act: MainActivity, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val outside = remember { MutableInteractionSource() }
    val inside = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(interactionSource = outside, indication = null) { onClose() },
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color(0xFF1C1C1E).copy(alpha = 0.97f),
            contentColor = Color.White,
            modifier = Modifier.padding(top = 18.dp).widthIn(max = 620.dp).fillMaxWidth(0.82f)
                .clickable(interactionSource = inside, indication = null) { },
        ) {
            Column(Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Control Center", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (battery.charging) Icon(Icons.Rounded.BatteryChargingFull, null, Modifier.size(18.dp), tint = GREEN)
                    Text("${battery.level}%", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CcButton(Icons.Rounded.Wifi, "Wi-Fi", BLUE) { ctx.openAction(if (Build.VERSION.SDK_INT >= 29) Sys.Panel.ACTION_WIFI else Sys.ACTION_WIFI_SETTINGS) }
                    CcButton(Icons.Rounded.Bluetooth, "Bluetooth", BLUE) { ctx.openAction(Sys.ACTION_BLUETOOTH_SETTINGS) }
                    CcButton(Icons.Rounded.DoNotDisturbOn, "Focus", INDIGO) { ctx.openAction("android.settings.ZEN_MODE_SETTINGS", fallback = Sys.ACTION_SOUND_SETTINGS) }
                    CcButton(Icons.Rounded.NightsStay, "Bedside", INDIGO) {
                        onClose()
                        vm.go(Screen.AMBIENT)
                    }
                    CcButton(Icons.Rounded.Settings, "Settings", Color(0xFF636366)) {
                        onClose()
                        vm.go(Screen.SETTINGS)
                    }
                    CcButton(Icons.Rounded.PowerSettingsNew, "Exit", RED) { act.exitToPhone() }
                }
                Spacer(Modifier.height(18.dp))
                var b by remember { mutableFloatStateOf(if (s.dashBrightness < 0f) 0.5f else s.dashBrightness) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Brightness6, null, Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = b,
                        onValueChange = {
                            b = it
                            act.previewBrightness(it)
                        },
                        onValueChangeFinished = { vm.updateSettings { st -> st.copy(dashBrightness = b.coerceAtLeast(0.02f)) } },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Pill("Auto", selected = s.dashBrightness < 0f) { vm.updateSettings { it.copy(dashBrightness = -1f) } }
                }
                VolumeRow()
            }
        }
    }
}

@Composable
private fun CcButton(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RoundBtn(56.dp, icon, tint = tint, onClick = onClick)
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomizeDialog(vm: MainViewModel, s: Settings, face: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customise") },
        text = {
            Column {
                Text("Colour", color = muted())
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ACCENTS.forEach { a ->
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(Color(a)).clickable { vm.updateSettings { it.copy(accent = a) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (s.accent == a) Box(Modifier.size(14.dp).clip(CircleShape).background(if (Color(a).luminance() > 0.6f) Color.Black else Color.White))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("Background", color = muted())
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WALLPAPERS.forEach { (id, name) ->
                        Pill(name.substringBefore(" ("), selected = s.wallpaperStyle == id) { vm.updateSettings { it.copy(wallpaperStyle = id) } }
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (s.faces.size > 1) {
                    Pill("Remove this face") {
                        vm.updateSettings { it.copy(faces = it.faces - face) }
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                vm.go(Screen.SETTINGS)
            }) { Text("All faces") }
        },
    )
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

// ================================================================== full weather page

@Composable
fun WeatherScreen(vm: MainViewModel) {
    val w by vm.weather.collectAsStateWithLifecycle()
    Backdrop {
        Column(Modifier.widthIn(max = 820.dp).fillMaxSize().safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState())) {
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
            Spacer(Modifier.height(10.dp))
            val updated = Instant.ofEpochMilli(w.fetchedAt).atZone(ZoneId.systemDefault()).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
            Text("Updated $updated" + (msg?.let { " · $it" } ?: "") + " · Open-Meteo", fontSize = 12.sp, color = muted(0.45f))
        }
    }
}
