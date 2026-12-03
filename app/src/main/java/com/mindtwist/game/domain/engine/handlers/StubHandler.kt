package com.mindtwist.game.domain.engine.handlers

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.domain.engine.GestureEvent
import com.mindtwist.game.domain.engine.InteractionHandler
import com.mindtwist.game.domain.engine.PuzzleResult

class StubHandler(private val puzzle: Puzzle) : InteractionHandler {
    override fun onGesture(event: GestureEvent): PuzzleResult = PuzzleResult.Progress()

    @Composable
    override fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Handler ${puzzle.type} coming in a later phase.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
