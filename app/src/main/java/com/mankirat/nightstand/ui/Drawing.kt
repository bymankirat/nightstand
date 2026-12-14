package com.mankirat.nightstand.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mankirat.nightstand.weather.Sky
import kotlinx.coroutines.delay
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

private fun g(hex: Long) = Color(hex)

/** Soft coloured lights that drift behind the sky, chosen by weather and time of day. */
fun auroraColors(sky: Sky?, phase: Phase): List<Color> {
    val wet = sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM
    val grey = sky == Sky.CLOUDY || sky == Sky.FOG
    return when {
        sky == Sky.SNOW -> listOf(g(0xFFBFD3EA), g(0xFF8FA9C6), g(0xFFE7EEF6), g(0xFF9DB4D3))
        phase == Phase.NIGHT && wet -> listOf(g(0xFF2A3B55), g(0xFF1E4A5A), g(0xFF34406B), g(0xFF1B2A44))
        phase == Phase.NIGHT -> listOf(g(0xFF4B36B0), g(0xFF0E7C8A), g(0xFF7A2FA3), g(0xFF1F3FA8))
        phase == Phase.SUNRISE -> listOf(g(0xFFFF9A62), g(0xFFF2647A), g(0xFF6A5ACD), g(0xFFFFC37A))
        phase == Phase.SUNSET -> listOf(g(0xFFFF7A45), g(0xFFB33F8C), g(0xFF3B2F8F), g(0xFFFFA15C))
        wet -> listOf(g(0xFF3E5673), g(0xFF2B3F57), g(0xFF5D7389), g(0xFF46607E))
        grey -> listOf(g(0xFF8A97A8), g(0xFF5E6B7D), g(0xFFA9B3BF), g(0xFF71808F))
        else -> listOf(g(0xFF4FA8FF), g(0xFFFFCF70), g(0xFF6FD6E6), g(0xFF2F7BE0))
    }
}

// x, y (fraction of screen), radius (fraction of the longer side), speed, phase
private val BLOBS = listOf(
    floatArrayOf(0.18f, 0.28f, 0.55f, 0.07f, 0f),
    floatArrayOf(0.82f, 0.22f, 0.50f, 0.06f, 2f),
    floatArrayOf(0.58f, 0.88f, 0.60f, 0.05f, 4f),
    floatArrayOf(0.08f, 0.92f, 0.42f, 0.08f, 1f),
)

/**
 * The live background. It moves slowly (20 frames a second, not 60, to save battery),
 * pauses when the screen is off or the app is hidden, and stands still if "Live background" is off.
 */
@Composable
fun LiveSky(sky: Sky?, phase: Phase, light: Boolean, animate: Boolean, wallpaper: ImageBitmap?) {
    val owner = LocalLifecycleOwner.current
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate, owner) {
        if (!animate) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                time = (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
                delay(50)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (wallpaper != null) {
            Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(if (light) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.4f)))
        } else {
            val base = skyColors(sky, phase).map { if (light) lerp(it, Color.White, 0.6f) else lerp(it, Color.Black, 0.35f) }
            val glow = auroraColors(sky, phase).map { if (light) lerp(it, Color.White, 0.3f) else it }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(base)))
            Canvas(Modifier.fillMaxSize()) {
                val t = time // read here, so only drawing repeats, not the whole screen
                val big = maxOf(size.width, size.height)
                BLOBS.forEachIndexed { i, b ->
                    val c = glow[i % glow.size]
                    val center = Offset(
                        size.width * (b[0] + 0.16f * sin(t * b[3] + b[4])),
                        size.height * (b[1] + 0.14f * cos(t * b[3] * 0.8f + b[4])),
                    )
                    val r = big * b[2]
                    drawCircle(
                        Brush.radialGradient(listOf(c.copy(alpha = if (light) 0.45f else 0.55f), c.copy(alpha = 0f)), center = center, radius = r),
                        radius = r, center = center,
                    )
                }
            }
            if (!light && phase == Phase.NIGHT && (sky == null || sky == Sky.CLEAR || sky == Sky.PARTLY)) Stars { time }
            if (sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM) Rain(if (light) Color(0x33405060) else Color(0x30FFFFFF)) { time }
            if (sky == Sky.SNOW) Snow(if (light) Color(0x77FFFFFF) else Color(0x60FFFFFF)) { time }
        }
        if (!light) {
            // a soft shade on the left, behind the clock, so text always reads well
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.38f), Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.18f)))))
        }
    }
}

@Composable
private fun Stars(time: () -> Float) {
    val pts = remember { List(80) { floatArrayOf(Random.nextFloat(), Random.nextFloat() * 0.75f, Random.nextFloat(), Random.nextFloat() * 6f) } }
    Canvas(Modifier.fillMaxSize()) {
        val t = time()
        pts.forEach { p ->
            val twinkle = 0.65f + 0.35f * sin(t * 1.3f + p[3])
            drawCircle(Color.White.copy(alpha = (0.18f + p[2] * 0.6f) * twinkle), radius = 0.8f + p[2] * 1.6f, center = Offset(p[0] * size.width, p[1] * size.height))
        }
    }
}

@Composable
private fun Rain(color: Color, time: () -> Float) {
    val drops = remember { List(45) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 0.6f) } }
    Canvas(Modifier.fillMaxSize()) {
        val t = time()
        drops.forEach { d ->
            val y = ((d[1] + t * 0.8f * d[2]) % 1f) * size.height
            val x = d[0] * size.width
            drawLine(color, Offset(x, y), Offset(x - 4f, y + 26f), strokeWidth = 2f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun Snow(color: Color, time: () -> Float) {
    val flakes = remember { List(40) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.6f + Random.nextFloat() * 0.8f) } }
    Canvas(Modifier.fillMaxSize()) {
        val t = time()
        flakes.forEach { f ->
            val y = ((f[1] + t * 0.05f * f[2]) % 1f) * size.height
            val x = f[0] * size.width + sin(t * 0.7f + f[1] * 10f) * 14f
            drawCircle(color, radius = 2f + f[2] * 2f, center = Offset(x, y))
        }
    }
}
