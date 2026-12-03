package com.mindtwist.game.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange

@Composable
fun VictoryScreenOverlay(
    levelId: Int,
    punchline: String,
    onNextClick: () -> Unit,
    onWatchAdClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "clap_anim")
    val clapAngle by infinite.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(260),
            repeatMode = RepeatMode.Reverse
        ),
        label = "clap_angle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NotebookPaperColor.copy(alpha = 0.96f))
    ) {
        ConfettiOverlay(visible = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SunnyYellow,
                border = BorderStroke(2.5.dp, InkDark)
            ) {
                Text(
                    text = "LEVEL $levelId CLEARED!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkDark,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = punchline,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = InkDark,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onWatchAdClick,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(2.5.dp, InkDark),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFCE93D8),
                        contentColor = InkDark
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 56.dp)
                ) {
                    Text(
                        text = "+1 Bulb (Ad)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onNextClick,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(2.5.dp, InkDark),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LimeGreenButton,
                        contentColor = InkDark
                    ),
                    modifier = Modifier.defaultMinSize(minWidth = 140.dp, minHeight = 56.dp)
                ) {
                    Text(
                        text = "NEXT",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Animated cheering / clapping cartoon arms
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                val count = 5
                val step = size.width / (count + 1)
                val skin = Color(0xFFFFCCBC)
                val sleeves = listOf(TwistOrange, Color(0xFF4FC3F7), LimeGreenButton, SunnyYellow, Color(0xFFCE93D8))
                for (i in 0 until count) {
                    val cx = step * (i + 1)
                    val dir = if (i % 2 == 0) clapAngle else -clapAngle
                    rotate(degrees = dir, pivot = Offset(cx, size.height)) {
                        // Arm
                        drawRoundRect(
                            color = sleeves[i % sleeves.size],
                            topLeft = Offset(cx - 16f, size.height * 0.35f),
                            size = Size(32f, size.height * 0.65f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = InkDark,
                            topLeft = Offset(cx - 16f, size.height * 0.35f),
                            size = Size(32f, size.height * 0.65f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(4f)
                        )
                        // Hand
                        drawCircle(skin, radius = 20f, center = Offset(cx, size.height * 0.28f))
                        drawCircle(InkDark, radius = 20f, center = Offset(cx, size.height * 0.28f), style = Stroke(4f))
                    }
                }
            }
        }
    }
}
