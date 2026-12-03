package com.mindtwist.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.mindtwist.game.ui.theme.MintGreen
import com.mindtwist.game.ui.theme.SkyBlue
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val speed: Float,
    val swayFreq: Float,
    val sizeDp: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val particles = remember {
        val colors = listOf(SunnyYellow, TwistOrange, SkyBlue, MintGreen, Color(0xFFAB47BC))
        List(42) { idx ->
            ConfettiParticle(
                xFraction = Random.nextFloat(),
                startYFraction = -Random.nextFloat() * 0.4f,
                speed = 0.45f + Random.nextFloat() * 0.45f,
                swayFreq = 2f + Random.nextFloat() * 4f,
                sizeDp = 6f + Random.nextFloat() * 8f,
                color = colors[idx % colors.size]
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visible) {
        var startNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            val yFrac = (p.startYFraction + elapsedSec * p.speed) % 1.2f
            val sway = sin(elapsedSec * p.swayFreq + p.xFraction * 10f) * 24f
            val px = p.xFraction * w + sway
            val py = yFrac * h
            val s = p.sizeDp * density
            drawRect(
                color = p.color,
                topLeft = Offset(px, py),
                size = Size(s, s * 0.65f)
            )
        }
    }
}
