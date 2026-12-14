package com.mankirat.nightstand.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat

data class CalEvent(val title: String, val begin: Long, val end: Long, val allDay: Boolean, val color: Int)

/** Reads upcoming events and reminders from the phone's own calendar (Google Calendar etc.). */
object CalendarRepo {
    fun upcoming(ctx: Context, days: Int = 3): List<CalEvent> {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val now = System.currentTimeMillis()
        val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(b, now - 86_400_000L)
        ContentUris.appendId(b, now + days * 86_400_000L)
        val proj = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
        )
        val out = mutableListOf<CalEvent>()
        try {
            ctx.contentResolver.query(b.build(), proj, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
                while (c.moveToNext()) {
                    val e = CalEvent(c.getString(0) ?: "(No title)", c.getLong(1), c.getLong(2), c.getInt(3) == 1, c.getInt(4))
                    if (e.end > now) out += e
                }
            }
        } catch (e: Exception) {
            // Calendar provider missing or blocked: show nothing.
        }
        return out.take(12)
    }
}
