package com.mankirat.nightstand

import android.annotation.SuppressLint
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mankirat.nightstand.ui.MainActivity
import com.mankirat.nightstand.weather.WeatherWorker

class NightstandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
        WeatherWorker.schedule(this)
    }
}

object Notifier {
    const val CH_ALARM = "alarm"
    const val CH_GENERAL = "general"
    const val CH_RETURN = "return"
    const val ID_ALARM = 1
    const val ID_BEDTIME = 2
    const val ID_RETURN = 3

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)!!
        nm.createNotificationChannel(
            NotificationChannel(CH_ALARM, "Alarms and timers", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null) // the alarm plays its own sound with rising volume
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        nm.createNotificationChannel(NotificationChannel(CH_GENERAL, "Bedtime reminders", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(
            NotificationChannel(CH_RETURN, "Return to Nightstand", NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) },
        )
    }

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 10,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    @SuppressLint("MissingPermission")
    private fun post(ctx: Context, id: Int, n: Notification) {
        try {
            val nm = NotificationManagerCompat.from(ctx)
            if (nm.areNotificationsEnabled()) nm.notify(id, n)
        } catch (e: SecurityException) {
        }
    }

    fun bedtime(ctx: Context) = post(
        ctx, ID_BEDTIME,
        NotificationCompat.Builder(ctx, CH_GENERAL)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle("Bedtime in 30 minutes")
            .setContentText("Time to wind down. Tap to open your bedside clock.")
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .build(),
    )

    fun showReturn(ctx: Context) = post(
        ctx, ID_RETURN,
        NotificationCompat.Builder(ctx, CH_RETURN)
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle("Nightstand")
            .setContentText("Tap to go back to your bedside clock")
            .setContentIntent(openApp(ctx))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setAutoCancel(true)
            .build(),
    )

    fun hideReturn(ctx: Context) = NotificationManagerCompat.from(ctx).cancel(ID_RETURN)
}
