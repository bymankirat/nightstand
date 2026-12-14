package com.mankirat.nightstand.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as Sys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.data.Site
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.mankirat.nightstand.data.ACCENTS
import com.mankirat.nightstand.data.FACE_NAMES
import com.mankirat.nightstand.data.WALLPAPERS
import kotlin.math.roundToInt

private data class Perms(
    val notifications: Boolean,
    val exactAlarms: Boolean,
    val fullScreen: Boolean,
    val calendar: Boolean,
    val location: Boolean,
    val songInfo: Boolean,
    val unrestricted: Boolean,
)

private fun readPerms(ctx: Context): Perms {
    val nm = ctx.getSystemService(NotificationManager::class.java)
    val am = ctx.getSystemService(AlarmManager::class.java)
    val pm = ctx.getSystemService(PowerManager::class.java)
    return Perms(
        notifications = NotificationManagerCompat.from(ctx).areNotificationsEnabled(),
        exactAlarms = if (Build.VERSION.SDK_INT >= 31) am?.canScheduleExactAlarms() ?: true else true,
        fullScreen = if (Build.VERSION.SDK_INT >= 34) nm?.canUseFullScreenIntent() ?: true else true,
        calendar = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED,
        location = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED,
        songInfo = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName),
        unrestricted = pm?.isIgnoringBatteryOptimizations(ctx.packageName) ?: false,
    )
}

@Composable
private fun SwitchRow(title: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 17.sp)
            if (sub != null) Text(sub, fontSize = 13.sp, color = muted())
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ClickRow(title: String, sub: String? = null, value: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 17.sp)
            if (sub != null) Text(sub, fontSize = 13.sp, color = muted())
        }
        if (value != null) Text(value, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun PermRow(title: String, sub: String, ok: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 17.sp)
            Text(sub, fontSize = 13.sp, color = muted())
        }
        if (ok) Text("Allowed", color = MaterialTheme.colorScheme.primary) else Pill("Allow", selected = true, onClick = onFix)
    }
}

@Composable
private fun SliderRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, label: (Float) -> String, onDone: (Float) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.padding(vertical = 6.dp)) {
        Row {
            Text(title, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text(label(v), color = muted())
        }
        Slider(value = v, onValueChange = { v = it }, valueRange = range, onValueChangeFinished = { onDone(v) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(h: Int, m: Int, is24: Boolean, title: String, onDone: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val st = rememberTimePickerState(initialHour = h, initialMinute = m, is24Hour = is24)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = { TextButton(onClick = { onDone(st.hour, st.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        text = { TimeInput(state = st) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel, s: Settings) {
    val ctx = LocalContext.current
    val places by vm.places.collectAsStateWithLifecycle()
    var timeDialog by remember { mutableStateOf<String?>(null) }
    var picker by remember { mutableStateOf<String?>(null) }

    // Re-check permissions whenever you come back from Android's settings pages.
    var resumes by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumes++ }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    val perms = remember(resumes) { readPerms(ctx) }

    val locAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.updateSettings { it.copy(useDeviceLocation = true) }
        resumes++
    }
    val calAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.refreshEvents()
        resumes++
    }
    val wallPick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            vm.updateSettings { it.copy(wallpaperUri = uri.toString()) }
        }
    }
    val pkgUri = Uri.parse("package:" + ctx.packageName)
    val photoPick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { runCatching { ctx.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
            vm.updateSettings { st ->
                st.copy(
                    photos = uris.map { it.toString() }.take(60),
                    faces = if ("photos" in st.faces) st.faces else FACE_NAMES.keys.filter { it in st.faces || it == "photos" },
                )
            }
        }
    }

    Backdrop {
        LazyColumn(Modifier.widthIn(max = 820.dp).fillMaxSize().safeDrawingPadding(), contentPadding = PaddingValues(20.dp)) {
            item { TopRow("Settings", onBack = { vm.go(Screen.DASHBOARD) }) }

            // ---------------- Look
            item { SectionTitle("Look") }
            item {
                Column {
                    Text("Theme", fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        THEMES.forEach { (id, name) -> Pill(name, selected = s.theme == id) { vm.updateSettings { it.copy(theme = id) } } }
                    }
                }
            }
            item { SwitchRow("24-hour clock", checked = s.use24h) { v -> vm.updateSettings { it.copy(use24h = v) } } }
            item { SwitchRow("Show seconds", "Uses a little more battery", s.showSeconds) { v -> vm.updateSettings { it.copy(showSeconds = v) } } }
            item { SwitchRow("Red night clock", "Easier on the eyes in the dark", s.nightRed) { v -> vm.updateSettings { it.copy(nightRed = v) } } }
            item {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text("Moving background", fontSize = 17.sp)
                    Text("The live sky only costs battery while it moves", fontSize = 13.sp, color = muted())
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("charging" to "While charging", "always" to "Always", "off" to "Never").forEach { (id, name) ->
                            Pill(name, selected = s.liveMode == id) { vm.updateSettings { it.copy(liveMode = id) } }
                        }
                    }
                }
            }
            item {
                ClickRow("Wallpaper", if (s.wallpaperUri.isBlank()) "Using the live sky background" else "Using your photo", if (s.wallpaperUri.isBlank()) "Choose" else "Remove") {
                    if (s.wallpaperUri.isBlank()) wallPick.launch(arrayOf("image/*")) else vm.updateSettings { it.copy(wallpaperUri = "") }
                }
            }
            item {
                var name by remember { mutableStateOf(s.userName) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { v -> name = v; vm.updateSettings { it.copy(userName = v.trim()) } },
                    label = { Text("Your name, for the greeting") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
            }

            // ---------------- Screen and battery
            item { SectionTitle("Screen and battery") }
            item {
                SliderRow("Bedside brightness", s.ambientBrightness, 0.01f..0.4f, { "${(it * 100).roundToInt()}%" }) { v ->
                    vm.updateSettings { it.copy(ambientBrightness = v) }
                }
            }
            item {
                SwitchRow("Keep the screen on only while charging", "When off, the screen stays on until you leave the app", s.keepOnOnlyCharging) { v ->
                    vm.updateSettings { it.copy(keepOnOnlyCharging = v) }
                }
            }
            item {
                ClickRow("Use as the screen saver", "Shows the Nightstand clock automatically while charging, even with the app closed") {
                    ctx.openAction(Sys.ACTION_DREAM_SETTINGS, fallback = Sys.ACTION_DISPLAY_SETTINGS)
                }
            }

            // ---------------- Night schedule
            item { SectionTitle("Night schedule") }
            item {
                SwitchRow("Switch to bedside mode at bedtime", "And back to the dashboard at wake-up time", s.autoNight) { v ->
                    vm.updateSettings { it.copy(autoNight = v) }
                }
            }
            item { ClickRow("Bedtime", value = fmtHM(s.bedtimeH, s.bedtimeM, s.use24h)) { timeDialog = "bed" } }
            item { ClickRow("Wake-up time", value = fmtHM(s.wakeH, s.wakeM, s.use24h)) { timeDialog = "wake" } }
            item {
                SwitchRow("Bedtime reminder", "A notification 30 minutes before bedtime", s.bedtimeReminder) { v ->
                    vm.updateSettings { it.copy(bedtimeReminder = v) }
                }
            }

            // ---------------- Weather
            item { SectionTitle("Weather") }
            item {
                SwitchRow("Use my location", "Checked once an hour, never tracked continuously", s.useDeviceLocation) { v ->
                    if (v && !perms.location) locAsk.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    else vm.updateSettings { it.copy(useDeviceLocation = v) }
                }
            }
            item {
                var q by remember { mutableStateOf("") }
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text("City: " + s.cityName.ifBlank { "not set" }, fontSize = 17.sp)
                    OutlinedTextField(
                        value = q, onValueChange = { q = it }, singleLine = true,
                        label = { Text("Search for a city") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { vm.searchCity(q) }),
                        trailingIcon = { TextButton(onClick = { vm.searchCity(q) }) { Text("Search") } },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
            places.forEach { p ->
                item {
                    ClickRow(p.name, listOf(p.region, p.country).filter { it.isNotBlank() }.joinToString(", ")) { vm.choosePlace(p) }
                }
            }
            item { SwitchRow("Fahrenheit and mph", checked = s.fahrenheit) { v -> vm.updateSettings { it.copy(fahrenheit = v) } } }
            item { ClickRow("Update weather now", "Free forecast from Open-Meteo.com, no API key needed") { vm.refreshWeather() } }

            // ---------------- Music
            item { SectionTitle("Music") }
            item {
                ClickRow("Music app", "The app the Music card opens and controls", s.musicPackage.takeIf { it.isNotBlank() }?.let { ctx.appLabel(it) } ?: "Choose") {
                    picker = "music"
                }
            }

            // ---------------- Shortcuts
            item { SectionTitle("Brave websites") }
            s.sites.forEach { site ->
                item {
                    ClickRow(site.name, site.url, "Remove") { vm.updateSettings { it.copy(sites = it.sites - site) } }
                }
            }
            item {
                var name by remember { mutableStateOf("") }
                var url by remember { mutableStateOf("") }
                Column(Modifier.padding(vertical = 6.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name, e.g. Netflix") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(url, { url = it }, label = { Text("Web address") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    Spacer(Modifier.height(8.dp))
                    Pill("Add website", selected = true) {
                        if (name.isNotBlank() && url.isNotBlank()) {
                            val full = if (url.trim().startsWith("http")) url.trim() else "https://" + url.trim()
                            val site = Site(name.trim(), full)
                            vm.updateSettings { it.copy(sites = it.sites + site) }
                            name = ""
                            url = ""
                        }
                    }
                }
            }
            item { SectionTitle("Favourite apps") }
            s.favApps.forEach { pkg ->
                item { ClickRow(ctx.appLabel(pkg) ?: pkg, value = "Remove") { vm.updateSettings { it.copy(favApps = it.favApps - pkg) } } }
            }
            item { ClickRow("Add an app shortcut", value = "Add") { picker = "fav" } }

            // ---------------- Faces
            item { SectionTitle("Faces (swipe left and right on the main screen)") }
            item {
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text("Colour", fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ACCENTS.forEach { a ->
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(Color(a)).clickable { vm.updateSettings { it.copy(accent = a) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (s.accent == a) Box(Modifier.size(12.dp).clip(CircleShape).background(if (Color(a).luminance() > 0.6f) Color.Black else Color.White))
                            }
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text("Background behind the faces", fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WALLPAPERS.forEach { (id, name) -> Pill(name, selected = s.wallpaperStyle == id) { vm.updateSettings { it.copy(wallpaperStyle = id) } } }
                    }
                }
            }
            FACE_NAMES.forEach { (key, label) ->
                item {
                    SwitchRow(label, checked = key in s.faces) { on ->
                        vm.updateSettings { st ->
                            val next = if (on) FACE_NAMES.keys.filter { it in st.faces || it == key } else st.faces - key
                            st.copy(faces = next.ifEmpty { listOf("modular") })
                        }
                    }
                }
            }
            item {
                ClickRow(
                    "Photos for the picture frame",
                    if (s.photos.isEmpty()) "None chosen yet" else "${s.photos.size} chosen, changes every 30 seconds",
                    if (s.photos.isEmpty()) "Choose" else "Change",
                ) { photoPick.launch(arrayOf("image/*")) }
            }
            if (s.photos.isNotEmpty()) {
                item { ClickRow("Remove all photos", value = "Remove") { vm.updateSettings { it.copy(photos = emptyList()) } } }
            }

            // ---------------- Permissions
            item { SectionTitle("Permissions") }
            item {
                PermRow("Notifications", "Needed for alarms and the bedtime reminder", perms.notifications) {
                    try {
                        ctx.startActivity(
                            Intent(Sys.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Sys.EXTRA_APP_PACKAGE, ctx.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } catch (e: Exception) {
                        ctx.openAction(Sys.ACTION_SETTINGS)
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 31) {
                item {
                    PermRow("Alarms on time", "Lets alarms ring at the exact minute", perms.exactAlarms) {
                        ctx.openAction(Sys.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkgUri)
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 34) {
                item {
                    PermRow("Full-screen alarms", "Shows the alarm over the lock screen", perms.fullScreen) {
                        ctx.openAction(Sys.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkgUri)
                    }
                }
            }
            item { PermRow("Calendar", "Shows your upcoming events", perms.calendar) { calAsk.launch(Manifest.permission.READ_CALENDAR) } }
            item {
                PermRow("Song info", "Shows the song and cover from your music app", perms.songInfo) {
                    ctx.openAction(Sys.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                }
            }
            item {
                PermRow("Unrestricted battery (optional)", "Only if weather stops updating in the background", perms.unrestricted) {
                    ctx.openAction(Sys.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                }
            }
            item {
                SwitchRow("\"Back to Nightstand\" notification", "A quiet notification when you leave the app, to come back quickly", s.returnNotification) { v ->
                    vm.updateSettings { it.copy(returnNotification = v) }
                }
            }

            // ---------------- About
            item { SectionTitle("About battery use") }
            item {
                Column {
                Text(
                    "Any phone with its screen on all night uses power, so keep it on the charger. Nightstand keeps that cost low: " +
                        "a black screen at 5% brightness, the clock redrawn once a minute, weather fetched once an hour, no GPS tracking and nothing running in the background except alarms. " +
                        "Off the charger the screen is allowed to turn off as normal.",
                    color = muted(), fontSize = 14.sp,
                )
                Spacer(Modifier.height(40.dp))
                }
            }
        }
    }

    when (timeDialog) {
        "bed" -> TimeDialog(s.bedtimeH, s.bedtimeM, s.use24h, "Bedtime", { h, m ->
            vm.updateSettings { it.copy(bedtimeH = h, bedtimeM = m) }
            timeDialog = null
        }, { timeDialog = null })
        "wake" -> TimeDialog(s.wakeH, s.wakeM, s.use24h, "Wake-up time", { h, m ->
            vm.updateSettings { it.copy(wakeH = h, wakeM = m) }
            timeDialog = null
        }, { timeDialog = null })
    }
    when (picker) {
        "music" -> AppPickerDialog("Choose your music app", { pkg ->
            vm.updateSettings { it.copy(musicPackage = pkg) }
            picker = null
        }, { picker = null })
        "fav" -> AppPickerDialog("Add an app shortcut", { pkg ->
            vm.updateSettings { it.copy(favApps = (it.favApps + pkg).distinct()) }
            picker = null
        }, { picker = null })
    }
}
