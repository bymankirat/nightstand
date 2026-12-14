package com.mankirat.nightstand.dream

import android.app.AlarmManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.text.format.DateFormat
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import com.mankirat.nightstand.weather.WeatherRepo
import com.mankirat.nightstand.weather.describe
import java.util.Date
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Android "Screen saver" (Daydream). When chosen in Display settings, the phone shows this
 * dim clock by itself whenever it is charging, without opening the app.
 */
class NightstandDream : DreamService() {
    private val handler = Handler(Looper.getMainLooper())
    private var box: LinearLayout? = null
    private var info: TextView? = null

    private val tick = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 60_000L - System.currentTimeMillis() % 60_000L + 50)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false

        val ink = Color.rgb(214, 217, 224)
        val dim = Color.argb(140, 214, 217, 224)
        val widthDp = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "h:mm"
            textSize = (widthDp * 0.22f).coerceIn(64f, 200f)
            setTextColor(ink)
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        val date = TextClock(this).apply {
            format24Hour = "EEEE, d MMMM"
            format12Hour = "EEEE, d MMMM"
            textSize = 20f
            setTextColor(dim)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        val line = TextView(this).apply {
            textSize = 17f
            setTextColor(dim)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        info = line
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(clock)
            addView(date)
            addView(line)
        }
        box = column
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(column, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
        setContentView(root)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        handler.post(tick)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(tick)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    private fun update() {
        val parts = mutableListOf<String>()
        WeatherRepo.cached(this)?.let { parts += "${it.temp.roundToInt()}°  ${describe(it.code)}" }
        getSystemService(AlarmManager::class.java)?.nextAlarmClock?.let {
            parts += "Alarm " + DateFormat.getTimeFormat(this).format(Date(it.triggerTime))
        }
        info?.text = parts.joinToString("     ")
        val d = resources.displayMetrics.density
        box?.translationX = Random.nextInt(-12, 13) * d
        box?.translationY = Random.nextInt(-12, 13) * d
    }
}
