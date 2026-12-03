package com.mindtwist.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mindtwist.game.ui.theme.InkDark

val WoodDeskColor = Color(0xFFE9C8A2)
val WoodGrainColor = Color(0xFFDEB98E)
val NotebookPaperColor = Color(0xFFFFFEFB)
val NotebookLineBlue = Color(0xFFE3EEF8)
val NotebookMarginRed = Color(0xFFE57373)
val LimeGreenButton = Color(0xFFB2EA66)

@Composable
fun NotebookPageContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        SpriteAssetCache.preloadAllAsync(context)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WoodDeskColor)
            .drawWithCache {
                onDrawBehind {
                    var gx = 36f
                    while (gx < size.width) {
                        drawLine(
                            color = WoodGrainColor,
                            start = Offset(gx, 0f),
                            end = Offset(gx + 14f, size.height),
                            strokeWidth = 3f
                        )
                        gx += 72f
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            shape = RoundedCornerShape(18.dp),
            color = NotebookPaperColor,
            shadowElevation = 8.dp,
            border = BorderStroke(2.dp, InkDark.copy(alpha = 0.25f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // GPU-cached ruled notebook lines + spiral binder holes
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            onDrawBehind {
                                val holeCount = 10
                                val spacing = size.width / (holeCount + 1)
                                for (i in 1..holeCount) {
                                    val hx = spacing * i
                                    drawCircle(
                                        color = WoodDeskColor,
                                        radius = 10f,
                                        center = Offset(hx, 26f)
                                    )
                                    drawCircle(
                                        color = InkDark.copy(alpha = 0.2f),
                                        radius = 10f,
                                        center = Offset(hx, 26f),
                                        style = Stroke(2f)
                                    )
                                }

                                var y = 110f
                                while (y < size.height - 20f) {
                                    drawLine(
                                        color = NotebookLineBlue,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 2f
                                    )
                                    y += 42f
                                }
                            }
                        }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 24.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun NotebookHeaderDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(NotebookMarginRed)
    )
}

@Composable
fun BrainMascotCanvas(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mascotBitmap = androidx.compose.runtime.remember {
        SpriteAssetCache.getOrLoad(context, "brain_mascot")
    }
    if (mascotBitmap != null) {
        Image(
            bitmap = mascotBitmap,
            contentDescription = "Mind Twist Mascot",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
        return
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) * 0.34f
        val pink = Color(0xFFF4A99A)

        drawLine(InkDark, Offset(cx - r * 0.9f, cy), Offset(cx - r * 1.35f, cy - r * 0.3f), 7f, StrokeCap.Round)
        drawLine(InkDark, Offset(cx + r * 0.9f, cy), Offset(cx + r * 1.35f, cy - r * 0.3f), 7f, StrokeCap.Round)
        drawLine(InkDark, Offset(cx - r * 0.4f, cy + r * 0.8f), Offset(cx - r * 0.45f, cy + r * 1.25f), 8f, StrokeCap.Round)
        drawLine(InkDark, Offset(cx + r * 0.4f, cy + r * 0.8f), Offset(cx + r * 0.45f, cy + r * 1.25f), 8f, StrokeCap.Round)

        drawCircle(pink, radius = r, center = Offset(cx, cy))
        drawCircle(InkDark, radius = r, center = Offset(cx, cy), style = Stroke(5f))

        drawCircle(InkDark, radius = r * 0.30f, center = Offset(cx - r * 0.34f, cy - r * 0.05f))
        drawCircle(InkDark, radius = r * 0.30f, center = Offset(cx + r * 0.34f, cy - r * 0.05f))
        drawLine(InkDark, Offset(cx - r * 0.1f, cy - r * 0.08f), Offset(cx + r * 0.1f, cy - r * 0.08f), 6f)
        drawArc(
            color = InkDark,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.25f, cy + r * 0.2f),
            size = androidx.compose.ui.geometry.Size(r * 0.5f, r * 0.3f),
            style = Stroke(4.5f, cap = StrokeCap.Round)
        )
    }
}
