package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.theme.InkDark
import com.mindtwist.game.ui.theme.MintGreen
import com.mindtwist.game.ui.theme.SunnyYellow
import com.mindtwist.game.ui.theme.TwistOrange
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull

class TwoFingerHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val mode: String =
        (puzzle.params["mode"] as? JsonPrimitive)?.contentOrNull ?: "spread"
    private val targetScale: Float =
        (puzzle.params["targetScale"] as? JsonPrimitive)?.floatOrNull
            ?: if (mode == "pinch") 0.65f else 1.8f

    private var currentScale: Float = 1.0f

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (event !is GestureEvent.TwoFingerZoom) {
            return PuzzleResult.Progress(mapOf("scale" to currentScale))
        }
        currentScale = (currentScale * event.zoomFactor).coerceIn(0.45f, 2.5f)
        val solved = if (mode == "pinch") {
            currentScale <= targetScale
        } else {
            currentScale >= targetScale
        }
        return if (solved) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Progress(mapOf("scale" to currentScale))
        }
    }

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val scale = progressState["scale"] as? Float ?: 1.0f
        val sceneVariant = (puzzle.assets["scene"] as? JsonPrimitive)?.contentOrNull ?: "ant"

        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(puzzle.id) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            onGesture(GestureEvent.TwoFingerZoom(zoom))
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (sceneVariant == "curtains") {
                    // Hidden sun behind two curtains that open as scale increases
                    drawCircle(
                        color = SunnyYellow,
                        radius = minOf(w, h) * 0.22f,
                        center = Offset(w / 2f, h / 2f)
                    )
                    val openProgress = ((scale - 1f) / (targetScale - 1f)).coerceIn(0f, 1f)
                    val curtainWidth = (w * 0.48f) * (1f - openProgress * 0.75f)
                    drawRect(TwistOrange, Offset(0f, h * 0.1f), Size(curtainWidth, h * 0.8f))
                    drawRect(TwistOrange, Offset(w - curtainWidth, h * 0.1f), Size(curtainWidth, h * 0.8f))
                } else {
                    // Scalable object (ant / balloon)
                    val radius = (minOf(w, h) * 0.14f) * scale
                    drawCircle(
                        color = if (mode == "pinch") TwistOrange else MintGreen,
                        radius = radius,
                        center = Offset(w / 2f, h / 2f)
                    )
                    drawCircle(
                        color = InkDark,
                        radius = radius,
                        center = Offset(w / 2f, h / 2f),
                        style = Stroke(5f)
                    )
                }
            }

            Text(
                text = "Pinch / Spread with 2 fingers (${"%.1f".format(scale)}x)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = InkDark.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            )
        }
    }
}
