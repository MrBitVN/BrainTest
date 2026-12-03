package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.CartoonCounterControl
import com.mindtwist.game.ui.components.CartoonNumpadControl
import com.mindtwist.game.ui.components.DraggableSceneLayer
import com.mindtwist.game.ui.components.StickFigureIllustration
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs

class InputNumberHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val sceneObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val uiMode: String =
        (puzzle.params["uiMode"] as? JsonPrimitive)?.contentOrNull ?: "numpad"

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (event !is GestureEvent.SubmitNumber) {
            return PuzzleResult.Progress()
        }
        val parsed = event.rawNumber.trim().toDoubleOrNull()
            ?: return PuzzleResult.Wrong("Enter a valid number!")

        val tolerance = (puzzle.params["tolerance"] as? JsonPrimitive)?.doubleOrNull ?: 1e-6
        val accepted = when (val ans = puzzle.answer) {
            is JsonPrimitive -> listOfNotNull(ans.doubleOrNull)
            is JsonArray -> ans.mapNotNull { it.jsonPrimitive.doubleOrNull }
            else -> emptyList()
        }

        val isCorrect = accepted.any { abs(it - parsed) <= tolerance }
        return if (isCorrect) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Wrong("Not quite! Try again.")
        }
    }

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        var numberText by rememberSaveable(puzzle.id) { mutableStateOf("") }
        var counterValue by rememberSaveable(puzzle.id) { mutableIntStateOf(0) }
        val illustration = (puzzle.assets["illustration"] as? JsonPrimitive)?.contentOrNull

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (sceneObjects.isNotEmpty()) {
                    var draggableObjs by remember(puzzle.id) { mutableStateOf(sceneObjects) }
                    val ids = remember(puzzle.id) {
                        sceneObjects.filter { it.zOrder >= 2 || uiMode == "counter" }.map { it.id }.toSet()
                    }
                    DraggableSceneLayer(
                        objects = draggableObjs,
                        draggableIds = ids,
                        onDragStart = { _, _, _ -> },
                        onDragMove = { _, _, _ -> },
                        onDragEnd = { id, nx, ny ->
                            draggableObjs = draggableObjs.map {
                                if (it.id == id) it.copy(x = nx, y = ny) else it
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    StickFigureIllustration(
                        key = illustration,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (uiMode == "counter") {
                CartoonCounterControl(
                    value = counterValue,
                    onValueChange = { counterValue = it },
                    onSubmit = { onGesture(GestureEvent.SubmitNumber(counterValue.toString())) }
                )
            } else {
                CartoonNumpadControl(
                    text = numberText,
                    onAppendDigit = { d ->
                        if (numberText.length < 6) numberText += d
                    },
                    onClear = { numberText = "" },
                    onSubmit = { onGesture(GestureEvent.SubmitNumber(numberText)) }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
