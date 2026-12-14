package com.mankirat.nightstand.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.mankirat.nightstand.weather.Sky
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ---------- weather icons, drawn in code (no image files) ----------

@Composable
fun WeatherGlyph(sky: Sky, day: Boolean, size: Dp, color: Color = LocalContentColor.current) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 24f
        fun sun(cx: Float, cy: Float, r: Float) {
            drawCircle(color, radius = r * s, center = Offset(cx * s, cy * s))
            for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4f
                drawLine(
                    color,
                    start = Offset((cx + cos(a) * (r + 1.8f)) * s, (cy + sin(a) * (r + 1.8f)) * s),
                    end = Offset((cx + cos(a) * (r + 3.6f)) * s, (cy + sin(a) * (r + 3.6f)) * s),
                    strokeWidth = 1.6f * s,
                    cap = StrokeCap.Round,
                )
            }
        }
        fun moon(cx: Float, cy: Float, r: Float) {
            val p1 = Path().apply { addOval(Rect(Offset(cx * s, cy * s), r * s)) }
            val p2 = Path().apply { addOval(Rect(Offset((cx + r * 0.55f) * s, (cy - r * 0.45f) * s), r * 0.85f * s)) }
            val m = Path()
            m.op(p1, p2, PathOperation.Difference)
            drawPath(m, color)
        }
        fun cloud(dx: Float, dy: Float) {
            drawCircle(color, radius = 4.2f * s, center = Offset((9f + dx) * s, (13f + dy) * s))
            drawCircle(color, radius = 5.5f * s, center = Offset((14f + dx) * s, (11f + dy) * s))
            drawRoundRect(color, topLeft = Offset((5f + dx) * s, (12.5f + dy) * s), size = Size(15.5f * s, 5f * s), cornerRadius = CornerRadius(2.5f * s))
        }
        fun drops() {
            for (i in 0..2) drawLine(color, Offset((8f + i * 4f) * s, 17f * s), Offset((7f + i * 4f) * s, 21f * s), strokeWidth = 1.6f * s, cap = StrokeCap.Round)
        }
        when (sky) {
            Sky.CLEAR -> if (day) sun(12f, 12f, 4.6f) else moon(12f, 12f, 7f)
            Sky.PARTLY -> {
                if (day) sun(8f, 8f, 3.2f) else moon(8f, 8f, 5f)
                cloud(1.5f, 2f)
            }
            Sky.CLOUDY -> cloud(0f, -1f)
            Sky.FOG -> for (i in 0..2) drawLine(color, Offset(4f * s, (8f + i * 4f) * s), Offset(20f * s, (8f + i * 4f) * s), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
            Sky.DRIZZLE, Sky.RAIN -> {
                cloud(0f, -3f)
                drops()
            }
            Sky.SNOW -> {
                cloud(0f, -3f)
                for (i in 0..2) drawCircle(color, radius = 1.2f * s, center = Offset((8f + i * 4f) * s, 19.5f * s))
            }
            Sky.STORM -> {
                cloud(0f, -3f)
                val p = Path().apply {
                    moveTo(12.5f * s, 15.5f * s); lineTo(10f * s, 19.5f * s); lineTo(12.5f * s, 19.5f * s)
                    lineTo(11f * s, 23f * s); lineTo(15f * s, 18.2f * s); lineTo(12.6f * s, 18.2f * s); close()
                }
                drawPath(p, color)
            }
        }
    }
}

enum class MediaIcon { PLAY, PAUSE, NEXT, PREV }

@Composable
fun MediaGlyph(icon: MediaIcon, size: Dp, color: Color = LocalContentColor.current) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        fun tri(x0: Float, x1: Float, right: Boolean) {
            val p = Path().apply {
                if (right) { moveTo(x0, h * 0.14f); lineTo(x1, h * 0.5f); lineTo(x0, h * 0.86f) } else { moveTo(x1, h * 0.14f); lineTo(x0, h * 0.5f); lineTo(x1, h * 0.86f) }
                close()
            }
            drawPath(p, color)
        }
        when (icon) {
            MediaIcon.PLAY -> tri(w * 0.24f, w * 0.88f, true)
            MediaIcon.PAUSE -> {
                drawRoundRect(color, topLeft = Offset(w * 0.2f, h * 0.14f), size = Size(w * 0.2f, h * 0.72f), cornerRadius = CornerRadius(w * 0.05f))
                drawRoundRect(color, topLeft = Offset(w * 0.6f, h * 0.14f), size = Size(w * 0.2f, h * 0.72f), cornerRadius = CornerRadius(w * 0.05f))
            }
            MediaIcon.NEXT -> {
                tri(w * 0.12f, w * 0.7f, true)
                drawRoundRect(color, topLeft = Offset(w * 0.72f, h * 0.14f), size = Size(w * 0.14f, h * 0.72f), cornerRadius = CornerRadius(w * 0.04f))
            }
            MediaIcon.PREV -> {
                tri(w * 0.3f, w * 0.88f, false)
                drawRoundRect(color, topLeft = Offset(w * 0.14f, h * 0.14f), size = Size(w * 0.14f, h * 0.72f), cornerRadius = CornerRadius(w * 0.04f))
            }
        }
    }
}

// ---------- sky background that follows weather and time of day ----------

enum class Phase { NIGHT, SUNRISE, DAY, SUNSET }

fun phaseOf(now: LocalTime, sunrise: LocalTime?, sunset: LocalTime?): Phase {
    val sr = sunrise ?: LocalTime.of(7, 0)
    val ss = sunset ?: LocalTime.of(19, 0)
    return when {
        now >= sr.minusMinutes(40) && now <= sr.plusMinutes(50) -> Phase.SUNRISE
        now >= ss.minusMinutes(50) && now <= ss.plusMinutes(40) -> Phase.SUNSET
        now > sr && now < ss -> Phase.DAY
        else -> Phase.NIGHT
    }
}

private fun c(hex: Long) = Color(hex)

fun skyColors(sky: Sky?, phase: Phase): List<Color> {
    val wet = sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM
    val grey = sky == Sky.CLOUDY || sky == Sky.FOG
    return when (phase) {
        Phase.NIGHT -> if (wet) listOf(c(0xFF04060C), c(0xFF0D1420), c(0xFF18222F)) else listOf(c(0xFF02030A), c(0xFF0A1130), c(0xFF1B2050))
        Phase.SUNRISE -> if (wet || grey) listOf(c(0xFF3B4558), c(0xFF8A7E86), c(0xFFC9A99A)) else listOf(c(0xFF2B3A67), c(0xFFE58C6A), c(0xFFF7C59F))
        Phase.SUNSET -> if (wet || grey) listOf(c(0xFF262A3D), c(0xFF5D4B62), c(0xFFA0767A)) else listOf(c(0xFF1E1B4B), c(0xFF7B3F8C), c(0xFFF08A5D))
        Phase.DAY -> when {
            wet -> listOf(c(0xFF27323F), c(0xFF435263), c(0xFF657586))
            grey -> listOf(c(0xFF4F5A6A), c(0xFF7E8896), c(0xFFADB4BE))
            sky == Sky.SNOW -> listOf(c(0xFF6F84A0), c(0xFFAABBCF), c(0xFFE2E9F1))
            else -> listOf(c(0xFF2F6FD0), c(0xFF6FB1EE), c(0xFFFFE1A1))
        }
    }
}

@Composable
fun SkyBackground(sky: Sky?, phase: Phase, light: Boolean, animate: Boolean, wallpaper: ImageBitmap?) {
    Box(Modifier.fillMaxSize()) {
        if (wallpaper != null) {
            Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(if (light) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.45f)))
        } else {
            val cols = skyColors(sky, phase).map { if (light) lerp(it, Color.White, 0.6f) else lerp(it, Color.Black, 0.22f) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(cols)))
            if (!light && phase == Phase.NIGHT && (sky == null || sky == Sky.CLEAR || sky == Sky.PARTLY)) Stars()
            if (animate && (sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM)) Rain(if (light) Color(0x33405060) else Color(0x2EFFFFFF))
            if (animate && sky == Sky.SNOW) Snow(if (light) Color(0x66FFFFFF) else Color(0x55FFFFFF))
        }
    }
}

@Composable
private fun Stars() {
    val pts = remember { List(70) { floatArrayOf(Random.nextFloat(), Random.nextFloat() * 0.7f, Random.nextFloat()) } }
    Canvas(Modifier.fillMaxSize()) {
        pts.forEach { p ->
            drawCircle(Color.White.copy(alpha = 0.2f + p[2] * 0.6f), radius = 0.8f + p[2] * 1.6f, center = Offset(p[0] * size.width, p[1] * size.height))
        }
    }
}

// Rain and snow are drawn in the draw phase only, so the rest of the screen is not redrawn.
@Composable
private fun Rain(color: Color) {
    val t by rememberInfiniteTransition(label = "rain").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "t",
    )
    val drops = remember { List(40) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 0.6f) } }
    Canvas(Modifier.fillMaxSize()) {
        drops.forEach { d ->
            val y = ((d[1] + t * d[2]) % 1f) * size.height
            val x = d[0] * size.width
            drawLine(color, Offset(x, y), Offset(x - 4f, y + 26f), strokeWidth = 2f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun Snow(color: Color) {
    val t by rememberInfiniteTransition(label = "snow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "t",
    )
    val flakes = remember { List(36) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.6f + Random.nextFloat() * 0.8f) } }
    Canvas(Modifier.fillMaxSize()) {
        flakes.forEach { f ->
            val y = ((f[1] + t * f[2]) % 1f) * size.height
            val x = f[0] * size.width + sin((t * 6.28f + f[1] * 10f)) * 12f
            drawCircle(color, radius = 2f + f[2] * 2f, center = Offset(x, y))
        }
    }
}
