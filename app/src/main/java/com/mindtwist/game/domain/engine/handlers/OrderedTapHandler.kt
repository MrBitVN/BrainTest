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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class OrderedTapHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val initialObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val currentObjects: MutableList<SceneObject> = initialObjects.toMutableList()
    private val expectedOrder: List<String> = parseOrder(puzzle)
    private val moveActorId: String? =
        (puzzle.params["moveActor"] as? JsonPrimitive)?.contentOrNull
    private val stepPositions: List<Pair<Float, Float>> = parseStepPositions(puzzle)

    private var stepIndex: Int = 0
    private val completedIds = mutableListOf<String>()

    override fun onGesture(event: GestureEvent): PuzzleResult {
        val tappedId = when (event) {
            is GestureEvent.Tap -> event.targetId
            is GestureEvent.TapAt -> SceneObject.hitTest(currentObjects, event.nx, event.ny)?.id
            else -> return PuzzleResult.Progress(snapshot())
        } ?: return PuzzleResult.Progress(snapshot())

        if (expectedOrder.isEmpty()) {
            return PuzzleResult.Wrong("No order configured.")
        }

        val expectedId = expectedOrder[stepIndex]
        return if (tappedId == expectedId) {
            completedIds.add(tappedId)
            val pos = stepPositions.getOrNull(stepIndex)
            if (moveActorId != null && pos != null) {
                val idx = currentObjects.indexOfFirst { it.id == moveActorId }
                if (idx >= 0) {
                    currentObjects[idx] = currentObjects[idx].copy(x = pos.first, y = pos.second)
                }
            }
            stepIndex++
            if (stepIndex >= expectedOrder.size) {
                PuzzleResult.Correct(puzzle.successMessage)
            } else {
                PuzzleResult.Progress(snapshot())
            }
        } else {
            stepIndex = 0
            completedIds.clear()
            currentObjects.clear()
            currentObjects.addAll(initialObjects)
            PuzzleResult.Wrong("Wrong order! Sequence reset.")
        }
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "step" to stepIndex,
        "completedIds" to completedIds.toList(),
        "objects" to currentObjects.toList()
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        @Suppress("UNCHECKED_CAST")
        val doneList = progressState["completedIds"] as? List<String> ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val sceneObjects = progressState["objects"] as? List<SceneObject> ?: currentObjects.toList()
        val badges = if (moveActorId == null) {
            doneList.mapIndexed { idx, id -> id to "#${idx + 1}" }.toMap()
        } else {
            emptyMap()
        }

        SceneObjectLayer(
            objects = sceneObjects,
            highlightedIds = if (moveActorId == null) doneList.toSet() else emptySet(),
            badges = badges,
            onTapNormalized = { nx, ny -> onGesture(GestureEvent.TapAt(nx, ny)) },
            modifier = modifier
        )
    }

    companion object {
        private fun parseOrder(puzzle: Puzzle): List<String> {
            val fromParams = (puzzle.params["order"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            if (!fromParams.isNullOrEmpty()) return fromParams
            return (puzzle.answer as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?: emptyList()
        }

        private fun parseStepPositions(puzzle: Puzzle): List<Pair<Float, Float>> {
            val arr = puzzle.params["stepPositions"] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { el ->
                val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                val x = obj["x"]?.jsonPrimitive?.floatOrNull ?: return@mapNotNull null
                val y = obj["y"]?.jsonPrimitive?.floatOrNull ?: return@mapNotNull null
                x to y
            }
        }
    }
}
