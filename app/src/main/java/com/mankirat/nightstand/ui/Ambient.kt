package com.mankirat.nightstand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.weather.describe
import com.mankirat.nightstand.weather.skyOf
import java.time.LocalDateTime
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Bedside (always-on) mode: pure black, dim text, minimal information, redrawn once a minute.
 * The clock drifts a few pixels each minute so it never burns into an OLED screen.
 */
@Composable
fun AmbientScreen(vm: MainViewModel, s: Settings, now: LocalDateTime, battery: Battery, onWake: () -> Unit) {
    val w by vm.weather.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val m by vm.media.state.collectAsStateWithLifecycle()
    val ink = if (s.nightRed) Color(0xFFFF453A) else Color(0xFFD6D9E0)
    val soft = ink.copy(alpha = 0.55f)
    val shiftX = remember(now.minute) { Random.nextInt(-14, 15) }
    val shiftY = remember(now.minute) { Random.nextInt(-14, 15) }
    val time = now.toLocalTime()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { onWake() } },
    ) {
        val scale = LocalDensity.current.fontScale
        val big = (minOf(maxWidth.value * 0.27f, maxHeight.value * 0.44f) / scale).sp
        val small = (minOf(maxWidth.value, maxHeight.value * 1.6f) * 0.045f / scale).coerceIn(15f, 30f).sp

        Column(
            Modifier.align(Alignment.Center).offset(shiftX.dp, shiftY.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(clockText(time, s.use24h), color = ink, fontSize = big, lineHeight = big, fontWeight = FontWeight.Thin)
                if (s.showSeconds) {
                    Text(
                        ":" + now.second.toString().padStart(2, '0'), color = soft, fontSize = big * 0.28f,
                        fontWeight = FontWeight.Light, modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                if (!s.use24h) {
                    Text(ampm(time), color = soft, fontSize = big * 0.18f, modifier = Modifier.padding(start = 8.dp, bottom = 14.dp))
                }
            }
            Text(dateText(now.toLocalDate()), color = soft, fontSize = small * 1.1f, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                w?.let { wx ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeatherGlyph(skyOf(wx.code), wx.isDay, 24.dp, soft)
                        Spacer(Modifier.width(8.dp))
                        Text("${wx.temp.roundToInt()}°  ${describe(wx.code)}", color = soft, fontSize = small)
                    }
                }
                next?.let { Text("Alarm  ${alarmWhen(it, s.use24h)}", color = soft, fontSize = small) }
            }
            if (m.playing && m.title != null) {
                Spacer(Modifier.height(10.dp))
                Text("♪  ${m.title}", color = soft.copy(alpha = 0.4f), fontSize = small * 0.85f, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (battery.charging) {
            Text(
                "${battery.level}%  charging", color = ink.copy(alpha = 0.22f), fontSize = 13.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
            )
        }
    }
}
