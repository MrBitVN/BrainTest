package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.SceneObject
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.SceneObjectLayer
import com.mindtwist.game.ui.theme.InkDark
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class MemorySequenceHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val baseObjects: List<SceneObject> = SceneObject.fromAssets(puzzle.assets)
    private val expectedOrder: List<String> = parseOrder(puzzle)
    private val hideQuestionAfterFirstTap: Boolean =
        (puzzle.params["hideQuestionAfterFirstTap"] as? JsonPrimitive)?.booleanOrNull ?: false

    override val handlesQuestionHeader: Boolean
        get() = hideQuestionAfterFirstTap

    private var stepIndex: Int = 0
    private val hiddenIds = mutableSetOf<String>()

    private fun visibleObjects(hidden: Set<String> = hiddenIds): List<SceneObject> =
        baseObjects.map { it.copy(visible = it.visible && it.id !in hidden) }

    override fun onGesture(event: GestureEvent): PuzzleResult {
        val tappedId = when (event) {
            is GestureEvent.Tap -> event.targetId
            is GestureEvent.TapAt -> SceneObject.hitTest(visibleObjects(), event.nx, event.ny)?.id
            else -> return PuzzleResult.Progress(snapshot())
        } ?: return PuzzleResult.Progress(snapshot())

        if (expectedOrder.isEmpty()) {
            return PuzzleResult.Wrong("No order configured.")
        }

        val expected = expectedOrder[stepIndex]
        return if (tappedId == expected) {
            hiddenIds.add(tappedId)
            stepIndex++
            if (stepIndex >= expectedOrder.size) {
                PuzzleResult.Correct(puzzle.successMessage)
            } else {
                PuzzleResult.Progress(snapshot())
            }
        } else {
            stepIndex = 0
            hiddenIds.clear()
            PuzzleResult.Wrong("Wrong order! Sequence reset.")
        }
    }

    private fun snapshot(): Map<String, Any?> = mapOf(
        "hiddenIds" to hiddenIds.toSet(),
        "step" to stepIndex
    )

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        @Suppress("UNCHECKED_CAST")
        val hidden = progressState["hiddenIds"] as? Set<String> ?: emptySet()
        val step = progressState["step"] as? Int ?: 0

        Column(modifier = modifier.fillMaxSize()) {
            if (hideQuestionAfterFirstTap) {
                val prompt = if (step == 0) puzzle.question else "Tap them in order"
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            SceneObjectLayer(
                objects = visibleObjects(hidden),
                onTapNormalized = { nx, ny -> onGesture(GestureEvent.TapAt(nx, ny)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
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
    }
}
