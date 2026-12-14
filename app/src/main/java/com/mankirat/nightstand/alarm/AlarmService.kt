package com.mankirat.nightstand.alarm

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings as Sys
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.mankirat.nightstand.Notifier
import com.mankirat.nightstand.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Plays the alarm: rising volume, vibration, full-screen alarm page, snooze and dismiss. */
class AlarmService : Service() {
    companion object {
        const val ACTION_RING = "ring"
        const val ACTION_SNOOZE = "snooze"
        const val ACTION_DISMISS = "dismiss"
        val ringing = MutableStateFlow<RingInfo?>(null)
        fun intent(ctx: Context, action: String) = Intent(ctx, AlarmService::class.java).setAction(action)
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { finishRinging() } // stops by itself after 10 minutes

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_RING -> {
                val info = RingInfo.from(intent)
                stopSound()
                ringing.value = info
                goForeground(info)
                startSound(info)
                if (info.vibrate) startVibration()
                handler.postDelayed(autoStop, 10 * 60_000L)
            }
            ACTION_SNOOZE -> {
                ringing.value?.let { AlarmScheduler.scheduleSnooze(this, it) }
                finishRinging()
            }
            ACTION_DISMISS -> finishRinging()
            else -> if (ringing.value == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun goForeground(info: RingInfo) {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val pageIntent = Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        val page = PendingIntent.getActivity(this, 20, pageIntent, flags)
        val snooze = PendingIntent.getService(this, 21, intent(this, ACTION_SNOOZE), flags)
        val dismiss = PendingIntent.getService(this, 22, intent(this, ACTION_DISMISS), flags)
        val now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val n = NotificationCompat.Builder(this, Notifier.CH_ALARM)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(info.label)
            .setContentText(now)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(page, true)
            .setContentIntent(page)
            .addAction(0, if (info.id == AlarmScheduler.TIMER_ID) "1 more minute" else "Snooze ${info.snoozeMin} min", snooze)
            .addAction(0, "Dismiss", dismiss)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(Notifier.ID_ALARM, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(Notifier.ID_ALARM, n)
        }
        // If the phone is in use (e.g. Nightstand is open), show the alarm page straight away.
        try { startActivity(pageIntent) } catch (e: Exception) { }
    }

    private fun startSound(info: RingInfo) {
        val am = getSystemService(AudioManager::class.java)!!
        if (am.getStreamVolume(AudioManager.STREAM_ALARM) == 0) {
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM) / 2, 0)
        }
        val uris = listOfNotNull(
            info.sound.takeIf { it.isNotBlank() }?.let { Uri.parse(it) },
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            Sys.System.DEFAULT_NOTIFICATION_URI,
        )
        val startVol = if (info.rampSec > 0) 0.05f else 1f
        for (u in uris) {
            var mp: MediaPlayer? = null
            try {
                mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                mp.setDataSource(this, u)
                mp.isLooping = true
                mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
                mp.prepare()
                mp.setVolume(startVol, startVol)
                mp.start()
                player = mp
                break
            } catch (e: Exception) {
                mp?.release()
            }
        }
        if (info.rampSec > 0) {
            val steps = info.rampSec * 2
            var k = 0
            handler.postDelayed(object : Runnable {
                override fun run() {
                    k++
                    val v = (0.05f + 0.95f * k / steps).coerceAtMost(1f)
                    player?.setVolume(v, v)
                    if (k < steps) handler.postDelayed(this, 500)
                }
            }, 500)
        }
    }

    @Suppress("DEPRECATION")
    private fun startVibration() {
        val v = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java)!!.defaultVibrator
        } else {
            getSystemService(Vibrator::class.java)!!
        }
        vibrator = v
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 900), 0)
        if (Build.VERSION.SDK_INT >= 33) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }

    private fun stopSound() {
        handler.removeCallbacksAndMessages(null)
        player?.let {
            try { it.stop() } catch (e: Exception) { }
            it.release()
        }
        player = null
        vibrator?.cancel()
    }

    private fun finishRinging() {
        stopSound()
        ringing.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSound()
        ringing.value = null
        super.onDestroy()
    }
}

/** The page that appears over the lock screen when an alarm rings. */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val info by AlarmService.ringing.collectAsState()
            LaunchedEffect(info) {
                if (info == null) {
                    delay(600)
                    if (AlarmService.ringing.value == null) finish()
                }
            }
            RingScreen(
                label = info?.label ?: "Alarm",
                snoozeText = if (info?.id == AlarmScheduler.TIMER_ID) "1 more minute" else "Snooze ${info?.snoozeMin ?: 9} min",
                onSnooze = { startService(AlarmService.intent(this, AlarmService.ACTION_SNOOZE)) },
                onDismiss = { startService(AlarmService.intent(this, AlarmService.ACTION_DISMISS)) },
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun RingScreen(label: String, snoozeText: String, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    val ink = Color(0xFFF2EEE6)
    val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(time, color = ink, fontSize = 96.sp, fontWeight = FontWeight.Thin)
            Text(label, color = ink.copy(alpha = 0.75f), fontSize = 26.sp)
            Spacer(Modifier.height(56.dp))
            Surface(onClick = onDismiss, shape = RoundedCornerShape(40.dp), color = ink, modifier = Modifier.width(280.dp).height(88.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("Dismiss", color = Color.Black, fontSize = 26.sp, fontWeight = FontWeight.Medium) }
            }
            Spacer(Modifier.size(18.dp))
            Surface(onClick = onSnooze, shape = RoundedCornerShape(40.dp), color = ink.copy(alpha = 0.14f), modifier = Modifier.width(280.dp).height(72.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(snoozeText, color = ink, fontSize = 22.sp, modifier = Modifier.padding(8.dp)) }
            }
        }
    }
}
