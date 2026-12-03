package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.DragEngine
import com.mindtwist.game.ui.components.SceneObjectLayer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlin.math.hypot

class DarknessHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val objects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val targetId: String = (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: ""
    private val lightRadius: Float =
        (puzzle.params["lightRadius"] as? JsonPrimitive)?.floatOrNull ?: 0.22f

    private var lightX: Float = 0.5f
    private var lightY: Float = 0.5f

    override fun onGesture(event: GestureEvent): PuzzleResult {
        return when (event) {
            is GestureEvent.LightMove -> {
                lightX = event.nx.coerceIn(0.05f, 0.95f)
                lightY = event.ny.coerceIn(0.05f, 0.95f)
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.TapAt -> {
                val hit = SceneObject.hitTest(objects, event.nx, event.ny)
                    ?: return PuzzleResult.Progress(snapshot())
                val dist = DragEngine.distance(hit.x, hit.y, lightX, lightY)
                if (dist > lightRadius + 0.08f) {
                    return PuzzleResult.Wrong("It's too dark there! Move the light first.")
                }
                if (hit.id == targetId) {
                    PuzzleResult.Correct(puzzle.successMessage)
                } else {
                    PuzzleResult.Wrong("Not that one!")
                }
            }
            is GestureEvent.Tap -> {
                if (event.targetId == targetId) PuzzleResult.Correct(puzzle.successMessage)
                else PuzzleResult.Wrong("Not that one!")
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "lightX" to lightX,
        "lightY" to lightY
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val lx = progressState["lightX"] as? Float ?: 0.5f
        val ly = progressState["lightY"] as? Float ?: 0.5f

        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(puzzle.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val activeId = down.id
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val h = size.height.coerceAtLeast(1).toFloat()
                        var moved = false
                        var lastNx = (down.position.x / w).coerceIn(0f, 1f)
                        var lastNy = (down.position.y / h).coerceIn(0f, 1f)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == activeId } ?: break
                            val nx = (change.position.x / w).coerceIn(0f, 1f)
                            val ny = (change.position.y / h).coerceIn(0f, 1f)
                            if (!moved && hypot(change.position.x - down.position.x, change.position.y - down.position.y) > 12f) {
                                moved = true
                            }
                            if (moved) {
                                change.consume()
                                lastNx = nx
                                lastNy = ny
                                onGesture(GestureEvent.LightMove(nx, ny))
                            }
                            if (!change.pressed) break
                        }
                        if (!moved) {
                            onGesture(GestureEvent.TapAt(lastNx, lastNy))
                        }
                    }
                }
        ) {
            SceneObjectLayer(
                objects = objects,
                modifier = Modifier.fillMaxSize()
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.95f))
                val center = Offset(lx * size.width, ly * size.height)
                val radiusPx = lightRadius * size.minDimension
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black, Color.Black, Color.Transparent),
                        center = center,
                        radius = radiusPx
                    ),
                    radius = radiusPx,
                    center = center,
                    blendMode = BlendMode.DstOut
                )
            }
        }
    }
}
