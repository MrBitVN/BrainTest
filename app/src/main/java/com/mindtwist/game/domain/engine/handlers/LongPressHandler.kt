package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.SceneObjectLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

class LongPressHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val objects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val holdMs: Long =
        (puzzle.params["holdMs"] as? JsonPrimitive)?.longOrNull?.coerceAtLeast(300L) ?: 1500L
    private val targetId: String =
        (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: ""

    private var holdingId: String? = null
    private var completed = false

    override fun onGesture(event: GestureEvent): PuzzleResult {
        return when (event) {
            is GestureEvent.LongPressStart -> {
                if (event.targetId == targetId) {
                    holdingId = event.targetId
                    completed = false
                    PuzzleResult.Progress(mapOf("holdingId" to event.targetId, "progress" to 0f))
                } else {
                    holdingId = null
                    PuzzleResult.Wrong("Hold the right target!")
                }
            }
            is GestureEvent.LongPressTick -> {
                if (!completed && holdingId == targetId && event.targetId == targetId) {
                    val progress = (event.elapsedMs.toFloat() / holdMs).coerceIn(0f, 1f)
                    if (event.elapsedMs >= holdMs) {
                        completed = true
                        holdingId = null
                        PuzzleResult.Correct(puzzle.successMessage)
                    } else {
                        PuzzleResult.Progress(mapOf("holdingId" to targetId, "progress" to progress))
                    }
                } else {
                    PuzzleResult.Progress()
                }
            }
            is GestureEvent.LongPressEnd -> {
                val wasHoldingTarget = holdingId == targetId && !completed
                holdingId = null
                if (wasHoldingTarget) {
                    PuzzleResult.Progress(mapOf("holdingId" to null, "progress" to 0f))
                } else {
                    PuzzleResult.Progress()
                }
            }
            else -> PuzzleResult.Progress()
        }
    }

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val sceneObjects = remember(puzzle.id) { objects }
        val holding = progressState["holdingId"] as? String
        val progress = progressState["progress"] as? Float ?: 0f
        val rings = if (holding != null && progress > 0f) mapOf(holding to progress) else emptyMap()
        val scope = rememberCoroutineScope()

        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(puzzle.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val nx = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val hit = SceneObject.hitTest(sceneObjects, nx, ny)
                        if (hit != null) {
                            onGesture(GestureEvent.LongPressStart(hit.id))
                            val startTime = System.currentTimeMillis()
                            val tickerJob = scope.launch {
                                while (isActive) {
                                    delay(16L)
                                    val elapsed = System.currentTimeMillis() - startTime
                                    onGesture(GestureEvent.LongPressTick(hit.id, elapsed))
                                    if (elapsed >= holdMs) break
                                }
                            }
                            waitForUpOrCancellation()
                            tickerJob.cancel()
                            onGesture(GestureEvent.LongPressEnd(hit.id))
                        }
                    }
                }
        ) {
            SceneObjectLayer(
                objects = sceneObjects,
                highlightedIds = if (holding != null) setOf(holding) else emptySet(),
                progressRings = rings,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
