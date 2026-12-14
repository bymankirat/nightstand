package com.mankirat.nightstand.ui

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mankirat.nightstand.data.Alarm
import com.mankirat.nightstand.data.Settings
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
private fun ScreenSurface(content: @Composable () -> Unit) = Backdrop { content() }

// ---------------------------------------------------------------- Alarms

@Composable
fun AlarmsScreen(vm: MainViewModel, s: Settings) {
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Alarm?>(null) }
    ScreenSurface {
        Column(Modifier.widthIn(max = 820.dp).fillMaxSize().safeDrawingPadding().padding(20.dp)) {
            TopRow("Alarms", onBack = { vm.go(Screen.DASHBOARD) }) {
                Pill("Add alarm", selected = true) { editing = Alarm(id = 0, hour = 7, minute = 0) }
            }
            if (alarms.isEmpty()) {
                Text("No alarms yet. Add one, and it will ring even when Nightstand is closed.", color = muted(), modifier = Modifier.padding(top = 20.dp))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(alarms, key = { it.id }) { a ->
                    Surface(
                        onClick = { editing = a },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.1f),
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    fmtHM(a.hour, a.minute, s.use24h), fontSize = 36.sp, fontWeight = FontWeight.Light,
                                    color = if (a.enabled) MaterialTheme.colorScheme.onBackground else muted(0.4f),
                                )
                                val bits = listOf(a.label, daysText(a.days), "Snooze ${a.snoozeMin} min").filter { it.isNotBlank() }
                                Text(bits.joinToString(" · "), fontSize = 14.sp, color = muted())
                            }
                            Switch(checked = a.enabled, onCheckedChange = { vm.toggleAlarm(a.id, it) })
                        }
                    }
                }
            }
        }
    }
    editing?.let { a ->
        AlarmEditor(
            a, s.use24h,
            onSave = { vm.saveAlarm(it); editing = null },
            onDelete = if (a.id != 0) ({ vm.deleteAlarm(a.id); editing = null }) else null,
            onDismiss = { editing = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditor(a: Alarm, h24: Boolean, onSave: (Alarm) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val time = rememberTimePickerState(initialHour = a.hour, initialMinute = a.minute, is24Hour = h24)
    var label by remember { mutableStateOf(a.label) }
    var days by remember { mutableStateOf(a.days) }
    var snooze by remember { mutableIntStateOf(a.snoozeMin) }
    var ramp by remember { mutableIntStateOf(a.rampSec) }
    var vibrate by remember { mutableStateOf(a.vibrate) }
    var sound by remember { mutableStateOf(a.sound) }
    val soundName = remember(sound) {
        if (sound.isBlank()) "Phone's default alarm"
        else runCatching { RingtoneManager.getRingtone(ctx, Uri.parse(sound))?.getTitle(ctx) }.getOrNull() ?: "Custom sound"
    }
    val tonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data ?: return@rememberLauncherForActivityResult
        IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)?.let { sound = it.toString() }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            sound = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (a.id == 0) "New alarm" else "Edit alarm") },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    a.copy(
                        hour = time.hour, minute = time.minute, label = label.trim(), days = days,
                        snoozeMin = snooze, rampSec = ramp, vibrate = vibrate, sound = sound, enabled = true,
                    ),
                )
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TimeInput(state = time)
                OutlinedTextField(
                    value = label, onValueChange = { label = it }, singleLine = true,
                    label = { Text("Name, e.g. Work or Gym") }, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text("Repeat", color = muted())
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DOW.forEach { (v, n) -> Pill(n, selected = v in days) { days = if (v in days) days - v else days + v } }
                }
                Spacer(Modifier.height(14.dp))
                Text("Snooze length", color = muted())
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 9, 10, 15, 20).forEach { m -> Pill("$m min", selected = snooze == m) { snooze = m } }
                }
                Spacer(Modifier.height(14.dp))
                Text("Volume rises gently over", color = muted())
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Off", 30 to "30 s", 60 to "1 min", 120 to "2 min").forEach { (v, n) ->
                        Pill(n, selected = ramp == v) { ramp = v }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Vibrate", modifier = Modifier.weight(1f))
                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                }
                Spacer(Modifier.height(10.dp))
                Text("Sound: $soundName", color = muted())
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("Default", selected = sound.isBlank()) { sound = "" }
                    Pill("Alarm tones") {
                        tonePicker.launch(
                            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true),
                        )
                    }
                    Pill("A song on my phone") { filePicker.launch(arrayOf("audio/*")) }
                }
            }
        },
    )
}

// ---------------------------------------------------------------- Timer, stopwatch, world clocks

private val ZONES = listOf(
    "Asia/Kolkata", "Europe/Dublin", "Europe/London", "Europe/Paris", "Europe/Madrid", "Europe/Oslo",
    "America/New_York", "America/Toronto", "America/Chicago", "America/Los_Angeles", "America/Vancouver",
    "Asia/Dubai", "Asia/Singapore", "Asia/Tokyo", "Asia/Shanghai", "Australia/Sydney", "Australia/Melbourne",
    "Pacific/Auckland", "Africa/Johannesburg",
)

fun mmss(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}" else "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(vm: MainViewModel, s: Settings) {
    ScreenSurface {
        Column(Modifier.widthIn(max = 820.dp).fillMaxSize().safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState())) {
            TopRow("Timer & clocks", onBack = { vm.go(Screen.DASHBOARD) })

            // Timer: rings through the alarm system, so it works with the app closed.
            SectionTitle("Timer")
            val timerRunning = s.timerEndAt > System.currentTimeMillis()
            val tick = rememberTicker(if (timerRunning || vm.swRunning) 200L else 0L)
            if (timerRunning) {
                Text(mmss(s.timerEndAt - tick), fontSize = 72.sp, fontWeight = FontWeight.Thin)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("+1 min") { vm.startTimerAt(s.timerEndAt + 60_000L) }
                    Pill("Cancel") { vm.cancelTimer() }
                }
            } else {
                var custom by remember { mutableIntStateOf(25) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5, 10, 15, 20, 30, 45, 60, 90).forEach { m ->
                        Pill("$m min") { vm.startTimerAt(System.currentTimeMillis() + m * 60_000L) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("−") { custom = (custom - 1).coerceAtLeast(1) }
                    Text("$custom min", fontSize = 22.sp, modifier = Modifier.width(90.dp))
                    Pill("+") { custom = (custom + 1).coerceAtMost(600) }
                    Pill("Start", selected = true) { vm.startTimerAt(System.currentTimeMillis() + custom * 60_000L) }
                }
            }

            SectionTitle("Stopwatch")
            // reading tick keeps this updating while the stopwatch runs
            val elapsed = if (tick >= 0) vm.swElapsed() else 0L
            Text(mmss(elapsed) + "." + ((elapsed % 1000) / 100), fontSize = 64.sp, fontWeight = FontWeight.Thin)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(if (vm.swRunning) "Stop" else "Start", selected = true) { vm.swToggle() }
                Pill(if (vm.swRunning) "Lap" else "Reset") { vm.swLapOrReset() }
            }
            vm.laps.forEachIndexed { i, lap ->
                Text("Lap ${vm.laps.size - i}    ${mmss(lap)}.${(lap % 1000) / 100}", color = muted(), modifier = Modifier.padding(top = 6.dp))
            }

            SectionTitle("World clocks")
            val here = ZonedDateTime.now()
            s.worldZones.forEach { z ->
                val t = runCatching { here.withZoneSameInstant(ZoneId.of(z)) }.getOrNull()
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(z.substringAfterLast('/').replace('_', ' '), fontSize = 18.sp, modifier = Modifier.weight(1f))
                    if (t != null) Text(fmtHM(t.hour, t.minute, s.use24h), fontSize = 22.sp, modifier = Modifier.padding(end = 12.dp))
                    Pill("Remove") { vm.updateSettings { st -> st.copy(worldZones = st.worldZones - z) } }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Add a city", color = muted())
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZONES.filter { it !in s.worldZones }.forEach { z ->
                    Pill(z.substringAfterLast('/').replace('_', ' ')) { vm.updateSettings { st -> st.copy(worldZones = st.worldZones + z) } }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
