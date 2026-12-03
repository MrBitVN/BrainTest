package com.mindtwist.game.domain.engine.handlers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.SceneObjectLayer
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

class MultiTapHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val baseObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val requiredTaps: Int =
        (puzzle.params["taps"] as? JsonPrimitive)?.intOrNull?.coerceAtLeast(1) ?: 5
    private val targetId: String =
        (puzzle.answer as? JsonPrimitive)?.contentOrNull ?: ""

    private val counts = mutableMapOf<String, Int>()
    private val revealedIds = mutableSetOf<String>()

    private fun currentObjects(): List<SceneObject> =
        baseObjects.map { obj ->
            if (obj.visible || obj.id in revealedIds) obj.copy(visible = true) else obj
        }

    override fun onGesture(event: GestureEvent): PuzzleResult {
        val tappedId = when (event) {
            is GestureEvent.Tap -> event.targetId
            is GestureEvent.TapAt -> SceneObject.hitTest(currentObjects(), event.nx, event.ny)?.id
            else -> return PuzzleResult.Progress(snapshot(null))
        } ?: return PuzzleResult.Progress(snapshot(null))

        val newCount = (counts[tappedId] ?: 0) + 1
        counts[tappedId] = newCount

        var revealedSomething = false
        for (obj in baseObjects) {
            val rule = obj.revealedBy ?: continue
            val parts = rule.split(":")
            val triggerId = parts[0]
            val triggerTaps = parts.getOrNull(1)?.toIntOrNull() ?: 1
            if (triggerId == tappedId && newCount >= triggerTaps && obj.id !in revealedIds) {
                revealedIds.add(obj.id)
                revealedSomething = true
            }
        }

        if (tappedId == targetId) {
            return if (newCount >= requiredTaps) {
                PuzzleResult.Correct(puzzle.successMessage)
            } else {
                PuzzleResult.Progress(snapshot(tappedId))
            }
        }

        if (revealedSomething || baseObjects.any { it.revealedBy?.startsWith(tappedId) == true }) {
            return PuzzleResult.Progress(snapshot(tappedId))
        }

        return PuzzleResult.Wrong("Wrong target!")
    }

    private fun snapshot(lastTappedId: String?): Map<String, Any?> = mapOf(
        "counts" to counts.toMap(),
        "revealedIds" to revealedIds.toSet(),
        "lastTappedId" to lastTappedId
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        @Suppress("UNCHECKED_CAST")
        val stateCounts = progressState["counts"] as? Map<String, Int> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val stateRevealed = progressState["revealedIds"] as? Set<String> ?: emptySet()
        val lastTapped = progressState["lastTappedId"] as? String

        val visibleObjects = remember(puzzle.id, stateRevealed) {
            baseObjects.map { obj ->
                if (obj.visible || obj.id in stateRevealed) obj.copy(visible = true) else obj
            }
        }

        val badges = stateCounts.mapValues { (id, count) ->
            if (id == targetId) "$count/$requiredTaps" else "$count"
        }

        SceneObjectLayer(
            objects = visibleObjects,
            highlightedIds = if (lastTapped != null) setOf(lastTapped) else emptySet(),
            badges = badges,
            onTapNormalized = { nx, ny -> onGesture(GestureEvent.TapAt(nx, ny)) },
            modifier = modifier
        )
    }
}
