package com.mankirat.nightstand.ui

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.net.Uri
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mankirat.nightstand.Notifier
import com.mankirat.nightstand.alarm.AlarmScheduler
import com.mankirat.nightstand.data.Alarm
import com.mankirat.nightstand.data.CalEvent
import com.mankirat.nightstand.data.CalendarRepo
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.data.Store
import com.mankirat.nightstand.media.MediaHub
import com.mankirat.nightstand.weather.Place
import com.mankirat.nightstand.weather.Weather
import com.mankirat.nightstand.weather.WeatherRepo
import com.mankirat.nightstand.weather.skyOf
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private var leaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { NightstandRoot(vm, this) }
    }

    override fun onStart() {
        super.onStart()
        Notifier.hideReturn(this)
        vm.onForeground(true)
    }

    override fun onStop() {
        super.onStop()
        vm.onForeground(false)
        if (!leaving && !isChangingConfigurations && vm.settings.value.returnNotification) Notifier.showReturn(this)
    }

    /** Brightness, keep-screen-on and full-screen depend on the mode. */
    fun applyWindow(ambient: Boolean, s: Settings, charging: Boolean) {
        val lp = window.attributes
        lp.screenBrightness = when {
            ambient -> s.ambientBrightness.coerceIn(0.01f, 1f)
            s.dashBrightness < 0f -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            else -> s.dashBrightness.coerceIn(0.02f, 1f)
        }
        window.attributes = lp
        if (!s.keepOnOnlyCharging || charging) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val c = WindowCompat.getInsetsController(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        // Full screen everywhere; swipe from the edge to see the status and navigation bars.
        c.hide(WindowInsetsCompat.Type.systemBars())
        val lightBars = !ambient && s.theme == "light"
        c.isAppearanceLightStatusBars = lightBars
        c.isAppearanceLightNavigationBars = lightBars
    }

    fun previewBrightness(v: Float) {
        val lp = window.attributes
        lp.screenBrightness = v.coerceIn(0.02f, 1f)
        window.attributes = lp
    }

    /** Bedside mode OFF: closes Nightstand completely and gives the phone back. */
    fun exitToPhone() {
        leaving = true
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Notifier.hideReturn(this)
        finishAndRemoveTask()
    }
}

@Composable
fun NightstandRoot(vm: MainViewModel, act: MainActivity) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val battery = rememberBattery()
    val now = rememberNow(s.showSeconds && (screen == Screen.AMBIENT || screen == Screen.DASHBOARD))
    LaunchedEffect(now.hour, now.minute) { vm.onMinute(now) }
    LaunchedEffect(screen, s, battery.charging) { act.applyWindow(screen == Screen.AMBIENT, s, battery.charging) }
    val typography = remember { interTypography() }
    MaterialTheme(colorScheme = schemeFor(s.theme), typography = typography) {
        CompositionLocalProvider(LocalLight provides (s.theme == "light")) {
            BackHandler(enabled = screen != Screen.DASHBOARD) { vm.go(Screen.DASHBOARD) }
            Box(Modifier.fillMaxSize()) {
                // StandBy draws its own black screen and live sky; the other pages sit on this one.
                if (screen != Screen.AMBIENT && screen != Screen.DASHBOARD) {
                    val ctx = LocalContext.current
                    val w by vm.weather.collectAsStateWithLifecycle()
                    val wall by produceState<ImageBitmap?>(null, s.wallpaperUri) {
                        value = if (s.wallpaperUri.isBlank()) null else withContext(Dispatchers.IO) { loadBitmap(ctx, Uri.parse(s.wallpaperUri)) }
                    }
                    val wx = w
                    LiveSky(
                        sky = wx?.let { skyOf(it.code) },
                        phase = phaseOf(now.toLocalTime(), wx?.sunrise, wx?.sunset),
                        light = s.theme == "light",
                        // Moving only while charging by default, so it never drains the battery.
                        animate = when (s.liveMode) {
                            "always" -> true
                            "off" -> false
                            else -> battery.charging
                        },
                        wallpaper = wall,
                    )
                }
                Crossfade(targetState = screen, animationSpec = tween(450), label = "screen") { sc ->
                    when (sc) {
                        Screen.AMBIENT -> AmbientScreen(vm, s, now, battery) { vm.go(Screen.DASHBOARD) }
                        Screen.DASHBOARD -> DashboardScreen(vm, s, now, battery, act)
                        Screen.WEATHER -> WeatherScreen(vm)
                        Screen.ALARMS -> AlarmsScreen(vm, s)
                        Screen.TOOLS -> ToolsScreen(vm, s)
                        Screen.SETTINGS -> SettingsScreen(vm, s)
                    }
                }
            }
        }
    }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val store = Store(app)

    val settings: StateFlow<Settings> = store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val alarms: StateFlow<List<Alarm>> = store.alarms.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val screen = MutableStateFlow(Screen.DASHBOARD)
    val weather = MutableStateFlow(WeatherRepo.cached(app))
    val weatherMsg = MutableStateFlow<String?>(null)
    val events = MutableStateFlow<List<CalEvent>>(emptyList())
    val nextAlarm = MutableStateFlow<Long?>(null)
    val places = MutableStateFlow<List<Place>>(emptyList())
    val media = MediaHub(app)

    // Stopwatch (kept here so it survives leaving the Tools screen)
    var swRunning by mutableStateOf(false)
    var swBase by mutableLongStateOf(0L)
    var swAcc by mutableLongStateOf(0L)
    val laps = mutableStateListOf<Long>()

    private var visible = false

    /** Which HomeView face was showing, so coming back from Settings returns to it. */
    var facePage = 0

    init {
        viewModelScope.launch {
            val s = store.settingsNow()
            if (s.autoNight && inNight(LocalTime.now(), s)) screen.value = Screen.AMBIENT
            AlarmScheduler.rescheduleAll(ctx, store.alarmsNow())
            AlarmScheduler.scheduleBedtime(ctx, s)
        }
        viewModelScope.launch {
            settings.collect { media.preferred = it.musicPackage }
        }
        viewModelScope.launch {
            alarms.collect { refreshNextAlarm() }
        }
    }

    private fun inNight(t: LocalTime, s: Settings): Boolean {
        val bed = LocalTime.of(s.bedtimeH, s.bedtimeM)
        val wake = LocalTime.of(s.wakeH, s.wakeM)
        return if (bed > wake) (t >= bed || t < wake) else (t >= bed && t < wake)
    }

    fun go(sc: Screen) {
        screen.value = sc
    }

    fun onForeground(on: Boolean) {
        visible = on
        if (on) {
            media.start()
            refreshEvents()
            refreshNextAlarm()
            val w = weather.value
            if (w == null || System.currentTimeMillis() - w.fetchedAt > 30 * 60_000L) refreshWeather()
        } else {
            media.stop()
        }
    }

    /** Runs once a minute while visible: next alarm, automatic night/morning switch, refreshes. */
    fun onMinute(t: LocalDateTime) {
        refreshNextAlarm()
        val s = settings.value
        if (s.autoNight) {
            if (t.hour == s.bedtimeH && t.minute == s.bedtimeM && screen.value == Screen.DASHBOARD) screen.value = Screen.AMBIENT
            if (t.hour == s.wakeH && t.minute == s.wakeM && screen.value == Screen.AMBIENT) screen.value = Screen.DASHBOARD
        }
        if (t.minute % 15 == 0) refreshEvents()
        val w = weather.value
        if (visible && t.minute % 5 == 0 && (w == null || System.currentTimeMillis() - w.fetchedAt > 60 * 60_000L)) refreshWeather()
    }

    fun refreshWeather() {
        viewModelScope.launch {
            weatherMsg.value = "Updating…"
            try {
                weather.value = WeatherRepo.refresh(ctx, store.settingsNow())
                weatherMsg.value = null
            } catch (e: Exception) {
                weatherMsg.value = e.message ?: "Couldn't update the weather"
            }
        }
    }

    fun refreshEvents() {
        viewModelScope.launch(Dispatchers.IO) { events.value = CalendarRepo.upcoming(ctx) }
    }

    fun refreshNextAlarm() {
        val sys = ctx.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime
        val own = alarms.value.filter { it.enabled }.minOfOrNull { it.nextTrigger().toInstant().toEpochMilli() }
        nextAlarm.value = listOfNotNull(sys, own).minOrNull()
    }

    fun updateSettings(f: (Settings) -> Settings) {
        viewModelScope.launch {
            val before = store.settingsNow()
            store.updateSettings(f)
            val after = store.settingsNow()
            AlarmScheduler.scheduleBedtime(ctx, after)
            if (before.cityName != after.cityName || before.fahrenheit != after.fahrenheit ||
                before.useDeviceLocation != after.useDeviceLocation || before.lat != after.lat
            ) {
                refreshWeather()
            }
        }
    }

    fun saveAlarm(a: Alarm) {
        viewModelScope.launch {
            store.updateAlarms { list ->
                val id = if (a.id == 0) (list.maxOfOrNull { it.id } ?: 0) + 1 else a.id
                (list.filter { it.id != id } + a.copy(id = id)).sortedBy { it.hour * 60 + it.minute }
            }
            AlarmScheduler.rescheduleAll(ctx, store.alarmsNow())
            delay(300)
            refreshNextAlarm()
        }
    }

    fun deleteAlarm(id: Int) {
        AlarmScheduler.cancel(ctx, id)
        viewModelScope.launch {
            store.updateAlarms { list -> list.filter { it.id != id } }
            delay(300)
            refreshNextAlarm()
        }
    }

    fun toggleAlarm(id: Int, on: Boolean) {
        viewModelScope.launch {
            store.updateAlarms { list -> list.map { if (it.id == id) it.copy(enabled = on) else it } }
            store.alarmsNow().firstOrNull { it.id == id }?.let { AlarmScheduler.schedule(ctx, it) }
            delay(300)
            refreshNextAlarm()
        }
    }

    fun searchCity(q: String) {
        if (q.isBlank()) return
        viewModelScope.launch {
            places.value = try { WeatherRepo.search(q) } catch (e: Exception) { emptyList() }
        }
    }

    fun choosePlace(p: Place) {
        places.value = emptyList()
        updateSettings { it.copy(cityName = p.name, lat = p.lat, lon = p.lon, hasPlace = true, useDeviceLocation = false) }
    }

    fun startTimerAt(endAt: Long) {
        AlarmScheduler.scheduleTimer(ctx, endAt)
        updateSettings { it.copy(timerEndAt = endAt) }
    }

    fun cancelTimer() {
        AlarmScheduler.cancelTimer(ctx)
        updateSettings { it.copy(timerEndAt = 0L) }
    }

    fun swElapsed(): Long = swAcc + if (swRunning) SystemClock.elapsedRealtime() - swBase else 0L

    fun swToggle() {
        if (swRunning) {
            swAcc += SystemClock.elapsedRealtime() - swBase
            swRunning = false
        } else {
            swBase = SystemClock.elapsedRealtime()
            swRunning = true
        }
    }

    fun swLapOrReset() {
        if (swRunning) {
            laps.add(0, swElapsed())
        } else {
            swAcc = 0L
            laps.clear()
        }
    }

    override fun onCleared() {
        media.stop()
    }
}
