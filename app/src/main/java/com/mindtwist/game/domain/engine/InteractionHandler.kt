package com.mindtwist.game.domain.engine

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mindtwist.game.data.model.Puzzle

interface InteractionHandler {
    val handlesQuestionHeader: Boolean get() = false

    fun onGesture(event: GestureEvent): PuzzleResult

    @Composable
    fun RenderScene(
        puzzle: Puzzle,
        progressState: Map<String, Any?>,
        onGesture: (GestureEvent) -> Unit,
        modifier: Modifier
    )
}
