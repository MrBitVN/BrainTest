package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult
import com.mindtwist.game.ui.components.StickFigureIllustration
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class ChoiceHandler(private val puzzle: Puzzle) : InteractionHandler {

    override fun onGesture(event: GestureEvent): PuzzleResult {
        if (event !is GestureEvent.SelectOption) {
            return PuzzleResult.Progress()
        }
        val selected = event.option.trim()
        val isCorrect = when (val ans = puzzle.answer) {
            is JsonPrimitive -> ans.content.trim().equals(selected, ignoreCase = true)
            is JsonArray -> ans.any {
                it.jsonPrimitive.contentOrNull?.trim()?.equals(selected, ignoreCase = true) == true
            }
            else -> false
        }
        return if (isCorrect) {
            PuzzleResult.Correct(puzzle.successMessage)
        } else {
            PuzzleResult.Wrong("Try again!")
        }
    }

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        val illustration = (puzzle.assets["illustration"] as? JsonPrimitive)?.contentOrNull
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            StickFigureIllustration(
                key = illustration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            puzzle.options.forEach { option ->
                OutlinedButton(
                    onClick = { onGesture(GestureEvent.SelectOption(option)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
