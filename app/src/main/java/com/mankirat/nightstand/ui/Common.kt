package com.mankirat.nightstand.ui

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.mankirat.nightstand.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Screen { AMBIENT, DASHBOARD, WEATHER, ALARMS, TOOLS, SETTINGS }

val LocalLight = staticCompositionLocalOf { false }

/** Inter: a clean typeface very close to Apple's San Francisco. Bundled, so it works offline. */
val Inter = FontFamily(
    Font(R.font.inter_200, FontWeight.ExtraLight),
    Font(R.font.inter_200, FontWeight.Thin),
    Font(R.font.inter_300, FontWeight.Light),
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
)

fun interTypography(): Typography {
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = Inter), displayMedium = t.displayMedium.copy(fontFamily = Inter),
        displaySmall = t.displaySmall.copy(fontFamily = Inter), headlineLarge = t.headlineLarge.copy(fontFamily = Inter),
        headlineMedium = t.headlineMedium.copy(fontFamily = Inter), headlineSmall = t.headlineSmall.copy(fontFamily = Inter),
        titleLarge = t.titleLarge.copy(fontFamily = Inter), titleMedium = t.titleMedium.copy(fontFamily = Inter),
        titleSmall = t.titleSmall.copy(fontFamily = Inter), bodyLarge = t.bodyLarge.copy(fontFamily = Inter),
        bodyMedium = t.bodyMedium.copy(fontFamily = Inter), bodySmall = t.bodySmall.copy(fontFamily = Inter),
        labelLarge = t.labelLarge.copy(fontFamily = Inter), labelMedium = t.labelMedium.copy(fontFamily = Inter),
        labelSmall = t.labelSmall.copy(fontFamily = Inter),
    )
}

val THEMES = listOf("amoled" to "AMOLED black", "midnight" to "Midnight", "dusk" to "Dusk", "light" to "Light")

fun schemeFor(theme: String): ColorScheme = when (theme) {
    "light" -> lightColorScheme(
        primary = Color(0xFF3657D6), background = Color(0xFFF3F1EC), surface = Color.White,
        onBackground = Color(0xFF16181C), onSurface = Color(0xFF16181C), surfaceVariant = Color(0xFFE7E4DD),
    )
    "midnight" -> darkColorScheme(
        primary = Color(0xFF9DB8FF), background = Color(0xFF060A17), surface = Color(0xFF0E1530),
        onBackground = Color(0xFFE7EBF6), onSurface = Color(0xFFE7EBF6), surfaceVariant = Color(0xFF18213F),
    )
    "dusk" -> darkColorScheme(
        primary = Color(0xFFFFB48F), background = Color(0xFF120A10), surface = Color(0xFF20141C),
        onBackground = Color(0xFFF6E7E9), onSurface = Color(0xFFF6E7E9), surfaceVariant = Color(0xFF2E1E28),
    )
    else -> darkColorScheme(
        primary = Color(0xFFAFC2FF), background = Color.Black, surface = Color(0xFF0D0D0F),
        onBackground = Color(0xFFEDEDED), onSurface = Color(0xFFEDEDED), surfaceVariant = Color(0xFF1A1A1E),
    )
}

/** The current time, updated once a minute (or second). Pauses when the app is not visible. */
@Composable
fun rememberNow(withSeconds: Boolean): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(withSeconds, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = LocalDateTime.now()
                val step = if (withSeconds) 1_000L else 60_000L
                delay(step - System.currentTimeMillis() % step + 5)
            }
        }
    }
    return now
}

/** A millisecond clock for timers and stopwatches; 0 period = stopped. */
@Composable
fun rememberTicker(periodMs: Long): Long {
    var t by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(periodMs, owner) {
        if (periodMs <= 0) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                t = System.currentTimeMillis()
                delay(periodMs)
            }
        }
    }
    return t
}

data class Battery(val level: Int = 0, val charging: Boolean = false, val source: String = "", val tempC: Float = 0f)

private fun readBattery(i: Intent?): Battery {
    if (i == null) return Battery()
    val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
    val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
    val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val source = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "charger"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "wireless"
        else -> ""
    }
    val charging = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return Battery(level * 100 / scale, charging, source, i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f)
}

/** Battery level and charging state; listens only while the app is on screen. */
@Composable
fun rememberBattery(): Battery {
    val ctx = LocalContext.current
    val filter = remember { IntentFilter(Intent.ACTION_BATTERY_CHANGED) }
    var b by remember { mutableStateOf(readBattery(ContextCompat.registerReceiver(ctx, null, filter, ContextCompat.RECEIVER_NOT_EXPORTED))) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        var registered = false
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { b = readBattery(i) }
        }
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_START && !registered) {
                ContextCompat.registerReceiver(ctx, r, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                registered = true
            } else if (e == Lifecycle.Event.ON_STOP && registered) {
                ctx.unregisterReceiver(r)
                registered = false
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            if (registered) ctx.unregisterReceiver(r)
        }
    }
    return b
}

// ---------- text helpers ----------

fun clockText(t: LocalTime, h24: Boolean): String = t.format(DateTimeFormatter.ofPattern(if (h24) "HH:mm" else "h:mm"))
fun ampm(t: LocalTime) = if (t.hour < 12) "AM" else "PM"
fun fmtHM(h: Int, m: Int, h24: Boolean): String {
    val t = LocalTime.of(h, m)
    return if (h24) clockText(t, true) else clockText(t, false) + " " + ampm(t)
}
fun dateText(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))

fun greeting(t: LocalDateTime, name: String): String {
    val g = when (t.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
    return if (name.isBlank()) g else "$g, $name"
}

fun alarmWhen(ms: Long, h24: Boolean): String {
    val z = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val day = when (z.toLocalDate()) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> z.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault()))
    }
    return "$day ${fmtHM(z.hour, z.minute, h24)}"
}

fun relTime(ms: Long): String {
    val mins = ((ms - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0)
    val h = mins / 60
    val m = mins % 60
    return if (h > 0) "in $h h $m min" else "in $m min"
}

val DOW = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

fun daysText(days: Set<Int>): String = when {
    days.isEmpty() -> "Once"
    days.size == 7 -> "Every day"
    days == setOf(1, 2, 3, 4, 5) -> "Weekdays"
    days == setOf(6, 7) -> "Weekends"
    else -> days.sorted().joinToString(" ") { d -> DOW.first { it.first == d }.second }
}

// ---------- opening other apps ----------

const val BRAVE = "com.brave.browser"

fun Context.launchApp(pkg: String): Boolean {
    val i = packageManager.getLaunchIntentForPackage(pkg) ?: return false
    return try {
        startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }
}

fun Context.openInBrave(url: String) {
    val view = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(Intent(view).setPackage(BRAVE))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Brave isn't installed, opening another browser", Toast.LENGTH_SHORT).show()
        try { startActivity(view) } catch (e2: Exception) { }
    }
}

fun Context.openBrave() {
    if (!launchApp(BRAVE)) openInBrave("https://play.google.com/store/apps/details?id=$BRAVE")
}

fun Context.openAction(action: String, data: Uri? = null, fallback: String = android.provider.Settings.ACTION_SETTINGS) {
    try {
        startActivity(Intent(action).apply { if (data != null) setData(data) }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        try { startActivity(Intent(fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e2: Exception) { }
    }
}

fun Context.appLabel(pkg: String): String? = try {
    packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
} catch (e: Exception) {
    null
}

fun Context.appIcon(pkg: String): ImageBitmap? = try {
    packageManager.getApplicationIcon(pkg).toBitmap(128, 128).asImageBitmap()
} catch (e: Exception) {
    null
}

data class AppEntry(val pkg: String, val label: String, val icon: ImageBitmap?)

fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val list = pm.queryIntentActivities(i, 0)
    return list.map { it.activityInfo.packageName }.distinct().filter { it != ctx.packageName }
        .map { pkg -> AppEntry(pkg, ctx.appLabel(pkg) ?: pkg, ctx.appIcon(pkg)) }
        .sortedBy { it.label.lowercase() }
}

/** Loads a photo scaled down to screen size, so it costs little memory. */
fun loadBitmap(ctx: Context, uri: Uri, maxDim: Int = 1600): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDim || bounds.outHeight / (sample * 2) >= maxDim) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
} catch (e: Exception) {
    null
}

// ---------- small building blocks ----------

@Composable
fun muted(a: Float = 0.6f): Color = LocalContentColor.current.copy(alpha = a)

private fun onColor(c: Color) = if (c.luminance() > 0.5f) Color.Black else Color.White

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) ink else ink.copy(alpha = 0.11f),
        contentColor = if (selected) onColor(ink) else ink,
        modifier = modifier.heightIn(min = 44.dp),
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), contentAlignment = Alignment.Center) {
            Text(text, fontSize = 15.sp, maxLines = 1)
        }
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val light = LocalLight.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = if (light) Color.White.copy(alpha = 0.66f) else Color.Black.copy(alpha = 0.32f),
        contentColor = LocalContentColor.current,
    ) {
        Column(Modifier.padding(20.dp)) {
            if (title != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = muted(0.65f), modifier = Modifier.weight(1f))
                    action?.invoke()
                }
            }
            content()
        }
    }
}

@Composable
fun TopRow(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Pill("‹  Back", onClick = onBack)
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun AppPickerDialog(title: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps(ctx) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text(title) },
        text = {
            val list = apps
            if (list == null) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    items(list, key = { it.pkg }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(a.pkg) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (a.icon != null) Image(a.icon, null, Modifier.size(40.dp)) else Spacer(Modifier.size(40.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(a.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
    )
}

/** A dimmed layer over the live sky for the Alarms, Timer, Weather and Settings pages. */
@Composable
fun Backdrop(content: @Composable BoxScope.() -> Unit) {
    val light = LocalLight.current
    Box(
        Modifier.fillMaxSize().background(if (light) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.TopCenter,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 26.dp, bottom = 6.dp))
}
