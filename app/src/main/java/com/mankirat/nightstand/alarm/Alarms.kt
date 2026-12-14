package com.mankirat.nightstand.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mankirat.nightstand.Notifier
import com.mankirat.nightstand.data.Alarm
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.data.Store
import com.mankirat.nightstand.ui.MainActivity
import com.mankirat.nightstand.weather.WeatherWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

data class RingInfo(
    val id: Int,
    val label: String,
    val snoozeMin: Int,
    val rampSec: Int,
    val vibrate: Boolean,
    val sound: String,
) {
    fun putInto(i: Intent): Intent = i
        .putExtra(EXTRA_ID, id).putExtra(EXTRA_LABEL, label).putExtra(EXTRA_SNOOZE, snoozeMin)
        .putExtra(EXTRA_RAMP, rampSec).putExtra(EXTRA_VIBRATE, vibrate).putExtra(EXTRA_SOUND, sound)

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_LABEL = "label"
        const val EXTRA_SNOOZE = "snooze"
        const val EXTRA_RAMP = "ramp"
        const val EXTRA_VIBRATE = "vibrate"
        const val EXTRA_SOUND = "sound"
        const val EXTRA_IS_SNOOZE = "isSnooze"

        fun from(i: Intent) = RingInfo(
            id = i.getIntExtra(EXTRA_ID, 0),
            label = i.getStringExtra(EXTRA_LABEL) ?: "Alarm",
            snoozeMin = i.getIntExtra(EXTRA_SNOOZE, 9),
            rampSec = i.getIntExtra(EXTRA_RAMP, 60),
            vibrate = i.getBooleanExtra(EXTRA_VIBRATE, true),
            sound = i.getStringExtra(EXTRA_SOUND) ?: "",
        )

        fun of(a: Alarm) = RingInfo(a.id, a.label.ifBlank { "Alarm" }, a.snoozeMin, a.rampSec, a.vibrate, a.sound)
    }
}

/**
 * Uses AlarmManager.setAlarmClock: the most reliable alarm Android offers. It wakes the phone
 * from Doze, shows in the status bar, and works with the app closed.
 */
object AlarmScheduler {
    const val ACTION_RING = "com.mankirat.nightstand.RING"
    const val ACTION_BEDTIME = "com.mankirat.nightstand.BEDTIME"
    const val TIMER_ID = -1
    private const val SNOOZE_BASE = 100_000
    private const val REQ_TIMER = 200_000
    private const val REQ_BEDTIME = 300_000

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)!!

    private fun ringIntent(ctx: Context, info: RingInfo, isSnooze: Boolean): Intent =
        info.putInto(Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_RING))
            .putExtra(RingInfo.EXTRA_IS_SNOOZE, isSnooze)

    private fun broadcast(ctx: Context, req: Int, i: Intent): PendingIntent =
        PendingIntent.getBroadcast(ctx, req, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun setExact(ctx: Context, at: Long, op: PendingIntent) {
        val show = PendingIntent.getActivity(
            ctx, 1, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        try {
            am(ctx).setAlarmClock(AlarmManager.AlarmClockInfo(at, show), op)
        } catch (e: SecurityException) {
            am(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
        }
    }

    fun schedule(ctx: Context, a: Alarm) {
        if (!a.enabled) {
            cancel(ctx, a.id)
            return
        }
        val at = a.nextTrigger().toInstant().toEpochMilli()
        setExact(ctx, at, broadcast(ctx, a.id, ringIntent(ctx, RingInfo.of(a), false)))
    }

    fun cancel(ctx: Context, id: Int) {
        val plain = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_RING)
        am(ctx).cancel(broadcast(ctx, id, plain))
        am(ctx).cancel(broadcast(ctx, SNOOZE_BASE + id, plain))
    }

    fun rescheduleAll(ctx: Context, alarms: List<Alarm>) = alarms.forEach { schedule(ctx, it) }

    fun scheduleSnooze(ctx: Context, info: RingInfo) {
        val at = System.currentTimeMillis() + info.snoozeMin.coerceAtLeast(1) * 60_000L
        setExact(ctx, at, broadcast(ctx, SNOOZE_BASE + info.id, ringIntent(ctx, info, true)))
    }

    fun scheduleTimer(ctx: Context, endAt: Long) {
        val info = RingInfo(TIMER_ID, "Timer finished", 1, 0, true, "")
        setExact(ctx, endAt, broadcast(ctx, REQ_TIMER, ringIntent(ctx, info, true)))
    }

    fun cancelTimer(ctx: Context) {
        am(ctx).cancel(broadcast(ctx, REQ_TIMER, Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_RING)))
    }

    /** A gentle "bedtime in 30 minutes" notification. Inexact on purpose: saves battery. */
    fun scheduleBedtime(ctx: Context, s: Settings) {
        val op = broadcast(ctx, REQ_BEDTIME, Intent(ctx, AlarmReceiver::class.java).setAction(ACTION_BEDTIME))
        am(ctx).cancel(op)
        if (!s.bedtimeReminder) return
        val now = ZonedDateTime.now()
        var t = now.withHour(s.bedtimeH).withMinute(s.bedtimeM).withSecond(0).withNano(0).minusMinutes(30)
        while (!t.isAfter(now)) t = t.plusDays(1)
        am(ctx).setWindow(AlarmManager.RTC_WAKEUP, t.toInstant().toEpochMilli(), 10 * 60_000L, op)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            AlarmScheduler.ACTION_RING -> {
                val info = RingInfo.from(intent)
                val svc = info.putInto(Intent(ctx, AlarmService::class.java).setAction(AlarmService.ACTION_RING))
                ContextCompat.startForegroundService(ctx, svc)
                val isSnooze = intent.getBooleanExtra(RingInfo.EXTRA_IS_SNOOZE, false)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val store = Store(ctx)
                        if (info.id == AlarmScheduler.TIMER_ID) {
                            store.updateSettings { it.copy(timerEndAt = 0L) }
                        } else if (!isSnooze) {
                            // One-off alarms switch off after ringing; repeating ones book the next day.
                            store.updateAlarms { list ->
                                list.map { a -> if (a.id == info.id && a.days.isEmpty()) a.copy(enabled = false) else a }
                            }
                            store.alarmsNow().firstOrNull { it.id == info.id && it.enabled }
                                ?.let { AlarmScheduler.schedule(ctx, it) }
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            AlarmScheduler.ACTION_BEDTIME -> {
                Notifier.bedtime(ctx)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        AlarmScheduler.scheduleBedtime(ctx, Store(ctx).settingsNow())
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

/** Restores alarms after a restart, a time change or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val store = Store(ctx)
                AlarmScheduler.rescheduleAll(ctx, store.alarmsNow())
                val s = store.settingsNow()
                AlarmScheduler.scheduleBedtime(ctx, s)
                if (s.timerEndAt > System.currentTimeMillis()) AlarmScheduler.scheduleTimer(ctx, s.timerEndAt)
                WeatherWorker.schedule(ctx)
            } finally {
                pending.finish()
            }
        }
    }
}
