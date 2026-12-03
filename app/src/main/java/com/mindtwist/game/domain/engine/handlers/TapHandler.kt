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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class TapHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val objects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val failOnEmptyTap: Boolean =
        (puzzle.params["failOnEmptyTap"] as? JsonPrimitive)?.booleanOrNull ?: false

    override fun onGesture(event: GestureEvent): PuzzleResult {
        val tappedId = when (event) {
            is GestureEvent.Tap -> event.targetId
            is GestureEvent.TapAt -> SceneObject.hitTest(objects, event.nx, event.ny)?.id
            else -> return PuzzleResult.Progress()
        }

        if (tappedId == null) {
            return if (failOnEmptyTap) {
                PuzzleResult.Wrong("Tap one of the objects!")
            } else {
                PuzzleResult.Progress()
            }
        }

        val accepted = when (val ans = puzzle.answer) {
            is JsonPrimitive -> listOfNotNull(ans.contentOrNull)
            is JsonArray -> ans.mapNotNull { it.jsonPrimitive.contentOrNull }
            else -> emptyList()
        }

        return if (tappedId in accepted) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Wrong("Not that one!")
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
        SceneObjectLayer(
            objects = sceneObjects,
            onTapNormalized = { nx, ny -> onGesture(GestureEvent.TapAt(nx, ny)) },
            modifier = modifier
        )
    }
}
