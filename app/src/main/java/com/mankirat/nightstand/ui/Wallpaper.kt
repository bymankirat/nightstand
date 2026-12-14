package com.mankirat.nightstand.ui

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mankirat.nightstand.weather.Sky
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Seconds, updated 25 times a second while [run] is true; otherwise frozen (no battery cost). */
@Composable
fun rememberMotionTime(run: Boolean): () -> Float {
    val owner = LocalLifecycleOwner.current
    var t by remember { mutableFloatStateOf((SystemClock.uptimeMillis() % 3_600_000L) / 1000f) }
    LaunchedEffect(run, owner) {
        if (!run) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                t = (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
                delay(40)
            }
        }
    }
    return { t }
}

/** The background behind the clock faces. */
@Composable
fun Wallpaper(style: String, sky: Sky?, now: LocalTime, sunrise: LocalTime?, sunset: LocalTime?, animate: Boolean, photos: List<String>) {
    when (style) {
        "black" -> Box(Modifier.fillMaxSize().background(Color.Black))
        "aurora" -> LiveSky(sky, phaseOf(now, sunrise, sunset), light = false, animate = animate, wallpaper = null, shade = false)
        "photos" -> if (photos.isEmpty()) DynamicLandscape(sky, now, sunrise, sunset, animate) else PhotoWall(photos, animate)
        else -> DynamicLandscape(sky, now, sunrise, sunset, animate)
    }
}

@Composable
private fun PhotoWall(photos: List<String>, animate: Boolean) {
    val ctx = LocalContext.current
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(photos) {
        while (photos.size > 1) {
            delay(45_000)
            index = (index + 1) % photos.size
        }
    }
    val uri = photos.getOrNull(index % maxOf(1, photos.size))
    val photo by produceState<ImageBitmap?>(null, uri) {
        value = if (uri == null) null else withContext(Dispatchers.IO) { loadBitmap(ctx, Uri.parse(uri), 1800) }
    }
    val time = rememberMotionTime(animate)
    Crossfade(targetState = photo, animationSpec = tween(1500), label = "wall") { p ->
        if (p != null) {
            Image(
                p, null,
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.06f + 0.04f * sin(time() * 0.05f)
                    scaleY = scaleX
                },
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black))
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
}

private fun smooth(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

private fun c(hex: Long) = Color(hex)

/**
 * An illustrated landscape that changes through the day: the sun rises and sets at the real
 * times for your city, the sky warms at dawn and dusk, stars and the moon come out at night,
 * and clouds and rain follow the forecast.
 */
@Composable
fun DynamicLandscape(sky: Sky?, now: LocalTime, sunrise: LocalTime?, sunset: LocalTime?, animate: Boolean) {
    val time = rememberMotionTime(animate)
    val stars = remember { List(120) { floatArrayOf(Random.nextFloat(), Random.nextFloat() * 0.55f, Random.nextFloat(), Random.nextFloat() * 6.3f) } }
    val drops = remember { List(70) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 0.6f) } }

    val sr = (sunrise ?: LocalTime.of(8, 30)).toSecondOfDay() / 60f
    val ss = (sunset ?: LocalTime.of(16, 30)).toSecondOfDay() / 60f
    val m = now.toSecondOfDay() / 60f
    val isDay = m in sr..ss
    val dayP = ((m - sr) / (ss - sr)).coerceIn(0f, 1f)
    val nightLen = 1440f - (ss - sr)
    val nightP = (((m - ss + 1440f) % 1440f) / nightLen).coerceIn(0f, 1f)
    // -1 (deep night) .. 0 (horizon) .. 1 (noon)
    val elev = if (isDay) sin(dayP * PI.toFloat()) else -sin(nightP * PI.toFloat())

    val wet = sky == Sky.RAIN || sky == Sky.DRIZZLE || sky == Sky.STORM
    val cloudy = when (sky) {
        Sky.CLEAR, null -> 0.15f
        Sky.PARTLY -> 0.45f
        Sky.SNOW -> 0.75f
        else -> 0.85f
    }
    // Sky colours: night → twilight → day, then greyed by cloud
    val dayK = smooth(0.05f, 0.35f, elev)
    val twiK = 1f - smooth(0.12f, 0.4f, kotlin.math.abs(elev))
    val nightTop = c(0xFF040714); val nightMid = c(0xFF0C1638); val nightLow = c(0xFF1F2B5C)
    val dayTop = c(0xFF2766D3); val dayMid = c(0xFF5FA6EE); val dayLow = c(0xFFCBE4F7)
    val twiTop = c(0xFF26306A); val twiMid = c(0xFF8A5AA6); val twiLow = c(0xFFFF9466)
    fun mix(n: Color, d: Color, t: Color): Color = lerp(lerp(n, d, dayK), t, twiK * 0.85f)
    val grey = cloudy * 0.6f * (0.35f + 0.65f * dayK) // keep the night blue even when cloudy
    fun dim(col: Color): Color = lerp(col, lerp(c(0xFF55606E), c(0xFF151A24), 1f - dayK), grey)
    val top = dim(mix(nightTop, dayTop, twiTop))
    val mid = dim(mix(nightMid, dayMid, twiMid))
    val low = dim(mix(nightLow, dayLow, twiLow))
    val dark = 1f - dayK

    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val w = size.width
            val h = size.height
            val ridges = (0 until 4).map { k ->
                Path().apply {
                    val base = h * (0.56f + k * 0.11f)
                    val amp = h * (0.13f - k * 0.02f)
                    moveTo(0f, h)
                    var x = 0f
                    val step = w / 140f
                    while (x <= w + step) {
                        val u = x / w * 2f * PI.toFloat()
                        val y = base - amp * (
                            0.55f * sin(u * (1.2f + k * 0.35f) + k * 1.7f) +
                                0.30f * sin(u * (2.9f + k * 0.8f) + k * 0.6f) +
                                0.15f * sin(u * (7.1f + k * 1.9f) + k)
                            )
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
            }
            onDrawBehind {
                val t = time()
                // sky
                drawRect(Brush.verticalGradient(listOf(top, mid, low), endY = h * 0.75f))
                // stars
                if (dark > 0.05f) {
                    stars.forEach { s ->
                        val tw = 0.6f + 0.4f * sin(t * (0.8f + s[2]) + s[3])
                        drawCircle(Color.White.copy(alpha = dark * (0.25f + s[2] * 0.65f) * tw * (1f - cloudy * 0.7f)), radius = 0.7f + s[2] * 1.6f, center = Offset(s[0] * w, s[1] * h))
                    }
                }
                // sun or moon on its arc
                val horizon = h * 0.6f
                if (isDay) {
                    val sx = w * (0.08f + 0.84f * dayP)
                    val sy = horizon - elev * h * 0.48f
                    val glowR = h * 0.55f
                    drawCircle(Brush.radialGradient(listOf(c(0xFFFFE7A8).copy(alpha = 0.55f * (1f - cloudy * 0.6f)), Color.Transparent), center = Offset(sx, sy), radius = glowR), glowR, Offset(sx, sy))
                    drawCircle(lerp(c(0xFFFFB25C), c(0xFFFFF4D6), dayK).copy(alpha = 1f - cloudy * 0.55f), h * 0.045f, Offset(sx, sy))
                } else {
                    val mx = w * (0.1f + 0.8f * nightP)
                    val my = horizon + elev * h * 0.45f
                    val r = h * 0.04f
                    drawCircle(Brush.radialGradient(listOf(c(0xFFCFD8FF).copy(alpha = 0.25f), Color.Transparent), center = Offset(mx, my), radius = r * 6), r * 6, Offset(mx, my))
                    val p1 = Path().apply { addOval(Rect(Offset(mx, my), r)) }
                    val p2 = Path().apply { addOval(Rect(Offset(mx + r * 0.45f, my - r * 0.3f), r * 0.9f)) }
                    val moon = Path().apply { op(p1, p2, PathOperation.Difference) }
                    drawPath(moon, c(0xFFF2F0E6).copy(alpha = 1f - cloudy * 0.5f))
                }
                // drifting clouds
                val cloudCol = lerp(c(0xFFFFFFFF), c(0xFF6B7690), dark)
                for (k in 0 until 6) {
                    val speed = 0.004f + k * 0.0015f
                    val cx = (((k * 0.23f + t * speed) % 1.5f) - 0.25f) * w
                    val cy = h * (0.12f + (k % 3) * 0.11f)
                    val r = h * (0.1f + (k % 2) * 0.05f)
                    val a = (0.18f + cloudy * 0.45f) * (if (k % 2 == 0) 1f else 0.7f)
                    for (j in 0..2) {
                        val o = Offset(cx + (j - 1) * r * 0.9f, cy + (if (j == 1) -r * 0.25f else 0f))
                        drawCircle(Brush.radialGradient(listOf(cloudCol.copy(alpha = a), cloudCol.copy(alpha = 0f)), center = o, radius = r * 1.3f), r * 1.3f, o)
                    }
                }
                // hills, far to near, with mist between them
                ridges.forEachIndexed { k, p ->
                    val depth = 0.38f + k * 0.17f
                    val col = lerp(lerp(low, c(0xFF2B3A6E), 0.35f), lerp(c(0xFF0D1430), c(0xFF05070F), dark * 0.6f), depth)
                    drawPath(p, col)
                    val mistY = h * (0.56f + k * 0.11f)
                    drawRect(
                        Brush.verticalGradient(listOf(low.copy(alpha = 0f), low.copy(alpha = 0.22f * (1f - k * 0.2f)), low.copy(alpha = 0f)), startY = mistY - h * 0.06f, endY = mistY + h * 0.1f),
                        topLeft = Offset(0f, mistY - h * 0.06f),
                        size = androidx.compose.ui.geometry.Size(w, h * 0.16f),
                    )
                }
                // rain
                if (wet) {
                    drops.forEach { d ->
                        val y = ((d[1] + t * 0.9f * d[2]) % 1f) * h
                        val x = d[0] * w
                        drawLine(Color.White.copy(alpha = 0.22f), Offset(x, y), Offset(x - 5f, y + 28f * d[2]), strokeWidth = 1.6f, cap = StrokeCap.Round)
                    }
                }
            }
        },
    )
}

/** A few rich colours taken from an album cover or app icon, for the moving background. */
fun artColors(b: Bitmap?): List<Color> {
    val fallback = listOf(c(0xFFFF375F), c(0xFF5E5CE6), c(0xFFBF5AF2), c(0xFF0A84FF))
    if (b == null) return fallback
    return try {
        val src = if (Build.VERSION.SDK_INT >= 26 && b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b
        val small = Bitmap.createScaledBitmap(src, 4, 4, true)
        val hsv = FloatArray(3)
        val cols = (0 until 16).map { small.getPixel(it % 4, it / 4) }.map { px ->
            android.graphics.Color.colorToHSV(px, hsv)
            val sat = hsv[1]
            hsv[1] = (hsv[1] * 1.35f).coerceIn(0.35f, 0.95f)
            hsv[2] = hsv[2].coerceIn(0.45f, 0.85f)
            Pair(sat, Color(android.graphics.Color.HSVToColor(hsv)))
        }.sortedByDescending { it.first }.map { it.second }
        val picked = mutableListOf<Color>()
        for (col in cols) {
            if (picked.none { o -> kotlin.math.abs(o.red - col.red) + kotlin.math.abs(o.green - col.green) + kotlin.math.abs(o.blue - col.blue) < 0.25f }) picked += col
            if (picked.size == 4) break
        }
        while (picked.size < 4) picked += (picked.getOrNull(0) ?: fallback[picked.size]).let { lerp(it, Color.Black, 0.3f) }
        picked
    } catch (e: Exception) {
        fallback
    }
}

/** Apple Music-style moving background built from the artwork's colours. */
@Composable
fun ArtFlow(colors: List<Color>, animate: Boolean) {
    val time = rememberMotionTime(animate)
    Canvas(Modifier.fillMaxSize()) {
        val t = time()
        drawRect(lerp(colors[0], Color.Black, 0.6f))
        val big = maxOf(size.width, size.height)
        for (i in 0 until 5) {
            val col = colors[i % colors.size]
            val p = i * 1.9f
            val center = Offset(
                size.width * (0.5f + 0.42f * sin(t * (0.07f + i * 0.013f) + p)),
                size.height * (0.5f + 0.4f * cos(t * (0.06f + i * 0.017f) + p * 1.3f)),
            )
            val r = big * (0.45f + 0.08f * sin(t * 0.2f + p))
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.9f), col.copy(alpha = 0f)), center = center, radius = r), r, center, blendMode = BlendMode.Screen)
        }
        drawRect(Color.Black.copy(alpha = 0.22f))
    }
}
