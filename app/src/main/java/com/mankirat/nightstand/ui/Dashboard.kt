package com.mankirat.nightstand.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as Sys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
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
import com.mankirat.nightstand.weather.Weather
import com.mankirat.nightstand.weather.describe
import com.mankirat.nightstand.weather.skyOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Interactive dashboard: weather, music, calendar, alarms, battery, world clocks and shortcuts. */
@Composable
fun DashboardScreen(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, act: MainActivity) {
    val ctx = LocalContext.current
    val w by vm.weather.collectAsStateWithLifecycle()
    val light = LocalLight.current
    val ink = if (light) Color(0xFF15171C) else Color.White
    val wall by produceState<ImageBitmap?>(null, s.wallpaperUri) {
        value = if (s.wallpaperUri.isBlank()) null else withContext(Dispatchers.IO) { loadBitmap(ctx, Uri.parse(s.wallpaperUri)) }
    }
    val wx = w
    val sky = wx?.let { skyOf(it.code) }
    val phase = phaseOf(now.toLocalTime(), wx?.sunrise, wx?.sunset)

    Box(Modifier.fillMaxSize()) {
        SkyBackground(sky, phase, light, s.animations, wall)
        CompositionLocalProvider(LocalContentColor provides ink) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(340.dp),
                modifier = Modifier.fillMaxSize().systemBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { Header(vm, s, now, wx, act) }
                if ("weather" in s.widgets) item { WeatherCard(vm, wx) }
                if ("music" in s.widgets) item { MusicCard(vm, s) }
                if ("calendar" in s.widgets) item { CalendarCard(vm, s) }
                if ("alarms" in s.widgets) item { AlarmsCard(vm, s) }
                if ("battery" in s.widgets) item { BatteryCard(battery) }
                if ("world" in s.widgets && s.worldZones.isNotEmpty()) item { WorldCard(vm, s, now) }
                if ("shortcuts" in s.widgets) item { ShortcutsCard(vm, s) }
                if ("quick" in s.widgets) item { QuickCard(vm, s, act) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(vm: MainViewModel, s: Settings, now: LocalDateTime, w: Weather?, act: MainActivity) {
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val time = now.toLocalTime()
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Bedside mode", selected = true) { vm.go(Screen.AMBIENT) }
            Pill("Alarms") { vm.go(Screen.ALARMS) }
            Pill("Timer & clocks") { vm.go(Screen.TOOLS) }
            Pill("Settings") { vm.go(Screen.SETTINGS) }
            Pill("Exit to phone") { act.exitToPhone() }
        }
        Spacer(Modifier.height(18.dp))
        Text(greeting(now, s.userName), fontSize = 20.sp, color = muted(0.75f))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val size = (minOf(maxWidth.value * 0.25f, 136f) / LocalDensity.current.fontScale).sp
            Row(verticalAlignment = Alignment.Bottom) {
                Text(clockText(time, s.use24h), fontSize = size, lineHeight = size, fontWeight = FontWeight.ExtraLight)
                if (s.showSeconds) {
                    Text(":" + now.second.toString().padStart(2, '0'), fontSize = size * 0.3f, color = muted(), modifier = Modifier.padding(bottom = 10.dp))
                }
                if (!s.use24h) Text(ampm(time), fontSize = size * 0.2f, color = muted(), modifier = Modifier.padding(start = 8.dp, bottom = 12.dp))
            }
        }
        Text(dateText(now.toLocalDate()), fontSize = 22.sp)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (w != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeatherGlyph(skyOf(w.code), w.isDay, 26.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("${w.temp.roundToInt()}°  ${describe(w.code)}", fontSize = 18.sp)
                    w.days.firstOrNull()?.let {
                        Text("   H ${it.max.roundToInt()}°  L ${it.min.roundToInt()}°", fontSize = 16.sp, color = muted())
                    }
                }
            }
            Text(
                next?.let { "Alarm ${alarmWhen(it, s.use24h)} · ${relTime(it)}" } ?: "No alarm set",
                fontSize = 16.sp, color = muted(0.75f),
            )
        }
    }
}

@Composable
private fun RowScope.Stat(label: String, value: String) {
    Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
        Text(label, fontSize = 12.sp, color = muted(0.55f))
        Text(value, fontSize = 17.sp)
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
            }
            Row(Modifier.fillMaxWidth()) {
                Stat("UV index", w.uv?.roundToInt()?.toString() ?: "–")
                Stat("Sunrise", w.sunrise?.toString() ?: "–")
                Stat("Sunset", w.sunset?.toString() ?: "–")
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                items(w.hours.take(12)) { h ->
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
            val lo = w.days.minOfOrNull { it.min } ?: 0.0
            val hi = w.days.maxOfOrNull { it.max } ?: 1.0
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
                        val start = ((d.min - lo) / span).toFloat()
                        val len = ((d.max - d.min) / span).toFloat().coerceAtLeast(0.05f)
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

@Composable
private fun RoundButton(size: Dp, filled: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    val ink = LocalContentColor.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) ink else ink.copy(alpha = 0.1f),
        contentColor = if (filled) (if (ink.luminance() > 0.5f) Color.Black else Color.White) else ink,
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun MusicCard(vm: MainViewModel, s: Settings) {
    val ctx = LocalContext.current
    val m by vm.media.state.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    val appName = remember(s.musicPackage) { if (s.musicPackage.isBlank()) null else ctx.appLabel(s.musicPackage) }
    val playingApp = remember(m.pkg) { m.pkg?.let { ctx.appLabel(it) } }
    val art = m.art
    val artImg = remember(art) { art?.asImageBitmap() }

    Panel(title = "Music", action = {
        Pill(appName?.let { "Open $it" } ?: "Choose music app") {
            if (s.musicPackage.isBlank() || !ctx.launchApp(s.musicPackage)) picking = true
        }
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)).background(LocalContentColor.current.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                if (artImg != null) Image(artImg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Text("♪", fontSize = 30.sp, color = muted())
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    m.title ?: if (m.access) "Nothing playing" else "Press play to start your music",
                    fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(m.artist ?: playingApp ?: appName ?: "", color = muted(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (m.artist != null && playingApp != null) Text(playingApp, fontSize = 12.sp, color = muted(0.45f))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            RoundButton(56.dp, onClick = { vm.media.prev() }) { MediaGlyph(MediaIcon.PREV, 20.dp) }
            RoundButton(72.dp, filled = true, onClick = {
                if (!m.access && m.pkg == null && s.musicPackage.isNotBlank() && !m.playing) ctx.launchApp(s.musicPackage)
                vm.media.playPause()
            }) { MediaGlyph(if (m.playing) MediaIcon.PAUSE else MediaIcon.PLAY, 26.dp) }
            RoundButton(56.dp, onClick = { vm.media.next() }) { MediaGlyph(MediaIcon.NEXT, 20.dp) }
        }
        Spacer(Modifier.height(8.dp))
        VolumeSlider()
        if (!m.access) {
            Spacer(Modifier.height(6.dp))
            Text(
                "To see the song name and cover, allow Nightstand to read media info from your music app. Play, pause and skip work without it.",
                fontSize = 13.sp, color = muted(),
            )
            Spacer(Modifier.height(8.dp))
            Pill("Allow song info") { ctx.openAction(Sys.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
        }
    }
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
private fun VolumeSlider() {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(AudioManager::class.java) }
    val max = remember { am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15 }
    var vol by remember { mutableFloatStateOf((am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0).toFloat() / max) }
    val ink = LocalContentColor.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Volume", fontSize = 13.sp, color = muted(), modifier = Modifier.width(62.dp))
        Slider(
            value = vol,
            onValueChange = {
                vol = it
                am?.setStreamVolume(AudioManager.STREAM_MUSIC, (it * max).roundToInt(), 0)
            },
            colors = SliderDefaults.colors(thumbColor = ink, activeTrackColor = ink, inactiveTrackColor = ink.copy(alpha = 0.2f)),
            modifier = Modifier.weight(1f),
        )
    }
}

private fun eventWhen(e: CalEvent, h24: Boolean): String {
    val zone = if (e.allDay) ZoneOffset.UTC else ZoneId.systemDefault()
    val z = Instant.ofEpochMilli(e.begin).atZone(zone)
    val today = LocalDate.now()
    val day = when (z.toLocalDate()) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> z.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
    }
    if (e.allDay) return "$day · All day"
    val end = Instant.ofEpochMilli(e.end).atZone(zone)
    return "$day · ${fmtHM(z.hour, z.minute, h24)} – ${fmtHM(end.hour, end.minute, h24)}"
}

@Composable
private fun CalendarCard(vm: MainViewModel, s: Settings) {
    val ctx = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (ok) vm.refreshEvents()
    }
    Panel(title = "Upcoming") {
        if (!granted) {
            Text("See today's events and reminders from your phone's calendar.", color = muted())
            Spacer(Modifier.height(10.dp))
            Pill("Show my calendar") { ask.launch(Manifest.permission.READ_CALENDAR) }
        } else if (events.isEmpty()) {
            Text("Nothing in the next 3 days.", color = muted())
        } else {
            events.take(6).forEach { e ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (e.color != 0) Color(e.color) else MaterialTheme.colorScheme.primary))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(e.title, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(eventWhen(e, s.use24h), fontSize = 13.sp, color = muted())
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmsCard(vm: MainViewModel, s: Settings) {
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    Panel(title = "Alarms", action = { Pill("Manage") { vm.go(Screen.ALARMS) } }) {
        Text(next?.let { alarmWhen(it, s.use24h) } ?: "No alarm set", fontSize = 30.sp, fontWeight = FontWeight.Light)
        next?.let { Text(relTime(it), color = muted()) }
        Spacer(Modifier.height(8.dp))
        alarms.take(4).forEach { a ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(fmtHM(a.hour, a.minute, s.use24h), fontSize = 20.sp)
                    Text(listOf(a.label, daysText(a.days)).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 13.sp, color = muted())
                }
                Switch(checked = a.enabled, onCheckedChange = { vm.toggleAlarm(a.id, it) })
            }
        }
        if (alarms.isEmpty()) Pill("Add an alarm") { vm.go(Screen.ALARMS) }
    }
}

@Composable
private fun BatteryCard(b: Battery) {
    val ink = LocalContentColor.current
    Panel(title = "Battery") {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${b.level}", fontSize = 48.sp, fontWeight = FontWeight.Light, lineHeight = 50.sp)
            Text("%", fontSize = 20.sp, modifier = Modifier.padding(bottom = 8.dp, start = 2.dp))
        }
        Text(if (b.charging) "Charging" + (if (b.source.isNotBlank()) " · ${b.source}" else "") else "On battery", color = muted())
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(ink.copy(alpha = 0.12f))) {
            Box(
                Modifier.fillMaxWidth(b.level / 100f).fillMaxHeight().clip(CircleShape)
                    .background(if (b.level <= 15 && !b.charging) Color(0xFFFF6B5A) else ink),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("Temperature " + String.format(Locale.US, "%.1f", b.tempC) + "°C", fontSize = 13.sp, color = muted())
    }
}

private fun cityOf(zone: String) = zone.substringAfterLast('/').replace('_', ' ')

@Composable
private fun WorldCard(vm: MainViewModel, s: Settings, now: LocalDateTime) {
    val here = now.atZone(ZoneId.systemDefault())
    Panel(title = "World clocks", action = { Pill("Edit") { vm.go(Screen.TOOLS) } }) {
        s.worldZones.forEach { z ->
            val zid = runCatching { ZoneId.of(z) }.getOrNull()
            if (zid != null) {
                val t: ZonedDateTime = here.withZoneSameInstant(zid)
                val diff = t.offset.totalSeconds - here.offset.totalSeconds
                val dayNote = when {
                    t.toLocalDate().isAfter(here.toLocalDate()) -> "Tomorrow · "
                    t.toLocalDate().isBefore(here.toLocalDate()) -> "Yesterday · "
                    else -> ""
                }
                val diffText = if (diff == 0) "Same time" else {
                    val h = abs(diff) / 3600
                    val m = abs(diff) % 3600 / 60
                    (if (diff > 0) "+" else "−") + h + (if (m > 0) ":" + m.toString().padStart(2, '0') else "") + " h"
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(cityOf(z), fontSize = 17.sp)
                        Text(dayNote + diffText, fontSize = 13.sp, color = muted())
                    }
                    Text(fmtHM(t.hour, t.minute, s.use24h), fontSize = 26.sp, fontWeight = FontWeight.Light)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortcutsCard(vm: MainViewModel, s: Settings) {
    val ctx = LocalContext.current
    Panel(title = "Brave & shortcuts", action = { Pill("Edit") { vm.go(Screen.SETTINGS) } }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Brave", selected = true) { ctx.openBrave() }
            Pill("Videos") { ctx.openInBrave("https://m.youtube.com") }
            s.sites.forEach { site -> Pill(site.name) { ctx.openInBrave(site.url) } }
        }
        if (s.favApps.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                s.favApps.forEach { pkg -> AppTile(pkg) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("To come back, open Nightstand again or tap its notification.", fontSize = 12.sp, color = muted(0.5f))
    }
}

@Composable
private fun AppTile(pkg: String) {
    val ctx = LocalContext.current
    val icon = remember(pkg) { ctx.appIcon(pkg) }
    val label = remember(pkg) { ctx.appLabel(pkg) ?: pkg }
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable { ctx.launchApp(pkg) }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) Image(icon, null, Modifier.size(46.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickCard(vm: MainViewModel, s: Settings, act: MainActivity) {
    val ctx = LocalContext.current
    val ink = LocalContentColor.current
    Panel(title = "Quick settings") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Wi-Fi") { ctx.openAction(if (Build.VERSION.SDK_INT >= 29) Sys.Panel.ACTION_WIFI else Sys.ACTION_WIFI_SETTINGS) }
            Pill("Bluetooth") { ctx.openAction(Sys.ACTION_BLUETOOTH_SETTINGS) }
            Pill("Volume") { ctx.openAction(if (Build.VERSION.SDK_INT >= 29) Sys.Panel.ACTION_VOLUME else Sys.ACTION_SOUND_SETTINGS) }
            Pill("Do not disturb") { ctx.openAction("android.settings.ZEN_MODE_SETTINGS", fallback = Sys.ACTION_SOUND_SETTINGS) }
            Pill("Battery saver") { ctx.openAction(Sys.ACTION_BATTERY_SAVER_SETTINGS) }
            Pill("Display") { ctx.openAction(Sys.ACTION_DISPLAY_SETTINGS) }
            Pill("All settings") { ctx.openAction(Sys.ACTION_SETTINGS) }
        }
        Spacer(Modifier.height(12.dp))
        Text("Screen brightness", fontSize = 13.sp, color = muted())
        var b by remember(s.dashBrightness) { mutableFloatStateOf(if (s.dashBrightness < 0f) 0.5f else s.dashBrightness) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = b,
                onValueChange = {
                    b = it
                    act.previewBrightness(it)
                },
                onValueChangeFinished = { vm.updateSettings { st -> st.copy(dashBrightness = b.coerceAtLeast(0.02f)) } },
                colors = SliderDefaults.colors(thumbColor = ink, activeTrackColor = ink, inactiveTrackColor = ink.copy(alpha = 0.2f)),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Pill("Auto", selected = s.dashBrightness < 0f) { vm.updateSettings { it.copy(dashBrightness = -1f) } }
        }
    }
}
