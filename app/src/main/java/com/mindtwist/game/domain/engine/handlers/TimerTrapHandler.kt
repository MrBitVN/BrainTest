package com.mindtwist.game.domain.engine.handlers

import android.view.Choreographer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.SceneObjectLayer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull

class TimerTrapHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val baseObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val durationSec: Float =
        (puzzle.params["durationSec"] as? JsonPrimitive)?.floatOrNull ?: 8f
    private val timerId: String =
        (puzzle.params["timerId"] as? JsonPrimitive)?.contentOrNull ?: "timer"
    private val mainTargetId: String =
        (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: "go_btn"

    private var timeLeft: Float = durationSec
    private var frozen: Boolean = false
    private var solved: Boolean = false

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (solved) return PuzzleResult.Correct(puzzle.successMessage)

        return when (event) {
            is GestureEvent.FrameTick -> {
                if (!frozen) {
                    timeLeft -= event.dtSeconds.coerceIn(0f, 0.05f)
                    if (timeLeft <= 0f) {
                        timeLeft = durationSec
                        return PuzzleResult.Wrong("Time ran out! Freeze the timer first.")
                    }
                }
                PuzzleResult.Progress(snapshot())
            }
            is GestureEvent.Tap -> handleTap(event.targetId)
            is GestureEvent.TapAt -> {
                val hit = SceneObject.hitTest(baseObjects, event.nx, event.ny)
                if (hit != null) handleTap(hit.id) else PuzzleResult.Progress(snapshot())
            }
            else -> PuzzleResult.Progress(snapshot())
        }
    }

    private fun handleTap(tappedId: String): PuzzleResult {
        if (tappedId == timerId) {
            frozen = true
            return PuzzleResult.Progress(snapshot())
        }
        if (tappedId == mainTargetId) {
            return if (frozen) {
                solved = true
                PuzzleResult.Correct(puzzle.successMessage)
            } else {
                PuzzleResult.Wrong("Too fast! Stop the countdown timer first.")
            }
        }
        return PuzzleResult.Wrong("Not that one!")
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "timeLeft" to timeLeft,
        "frozen" to frozen
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, puzzle.id) {
            var running = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            var lastNanos = 0L

            val callback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    if (!running) return
                    if (lastNanos != 0L) {
                        val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
                        onGesture(GestureEvent.FrameTick(dt))
                    }
                    lastNanos = frameTimeNanos
                    Choreographer.getInstance().postFrameCallback(this)
                }
            }
            if (running) Choreographer.getInstance().postFrameCallback(callback)

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (!running) {
                            running = true
                            lastNanos = 0L
                            Choreographer.getInstance().postFrameCallback(callback)
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        running = false
                        Choreographer.getInstance().removeFrameCallback(callback)
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                running = false
                lifecycleOwner.lifecycle.removeObserver(observer)
                Choreographer.getInstance().removeFrameCallback(callback)
            }
        }

        val currentTime = progressState["timeLeft"] as? Float ?: durationSec
        val isFrozen = progressState["frozen"] as? Boolean ?: false

        val displayObjects = baseObjects.map { obj ->
            if (obj.id == timerId) {
                val sec = currentTime.toInt().coerceAtLeast(0)
                obj.copy(
                    label = if (isFrozen) "FROZEN ($sec)" else "${sec}s",
                    colorHex = if (isFrozen) "#80DEEA" else "#FF8A65"
                )
            } else {
                obj
            }
        }

        Box(modifier = modifier.fillMaxSize()) {
            SceneObjectLayer(
                objects = displayObjects,
                highlightedIds = if (isFrozen) setOf(timerId) else emptySet(),
                onTapNormalized = { nx, ny -> onGesture(GestureEvent.TapAt(nx, ny)) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
