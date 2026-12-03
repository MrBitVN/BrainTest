package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.CartoonAlphabetControl
import com.mindtwist.game.ui.components.StickFigureIllustration
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class InputTextHandler(private val puzzle: Puzzle) : InteractionHandler {

    private val uiMode: String =
        (puzzle.params["uiMode"] as? JsonPrimitive)?.contentOrNull ?: "text_field"

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (event !is GestureEvent.SubmitText) {
            return PuzzleResult.Progress()
        }
        val normalized = normalize(event.text)
        if (normalized.isEmpty()) {
            return PuzzleResult.Wrong("Enter an answer first!")
        }
        val accepted = when (val ans = puzzle.answer) {
            is JsonPrimitive -> listOf(normalize(ans.content))
            is JsonArray -> ans.mapNotNull { it.jsonPrimitive.contentOrNull?.let(::normalize) }
            else -> emptyList()
        }
        return if (normalized in accepted) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Wrong("Not quite!")
        }
    }

    private fun normalize(value: String): String =
        value.trim().lowercase().replace(Regex("\\s+"), " ")

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        var text by rememberSaveable(puzzle.id) { mutableStateOf("") }
        val illustration = (puzzle.assets["illustration"] as? JsonPrimitive)?.contentOrNull

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (uiMode == "az_grid") {
                CartoonAlphabetControl(
                    text = text,
                    onSelectLetter = { ch -> if (text.length < 10) text += ch },
                    onClear = { text = "" },
                    onSubmit = { onGesture(GestureEvent.SubmitText(text)) }
                )
            } else {
                StickFigureIllustration(
                    key = illustration,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Your answer") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { onGesture(GestureEvent.SubmitText(text)) }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onGesture(GestureEvent.SubmitText(text)) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Submit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
