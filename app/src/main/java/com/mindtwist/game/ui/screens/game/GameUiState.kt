package com.mindtwist.game.ui.screens.game

import com.mindtwist.game.data.model.Puzzle
import com.mindtwist.game.data.model.UserProgress

data class GameUiState(
    val isLoading: Boolean = true,
    val puzzle: Puzzle? = null,
    val totalLevels: Int = 0,
    val bulbs: Int = UserProgress.INITIAL_BULBS,
    val hintTier: Int = 0,
    val vibrationEnabled: Boolean = true,
    val hintStatusMessage: String? = null,
    val progressState: Map<String, Any?> = emptyMap(),
    val isSolved: Boolean = false,
    val successMessage: String = "",
    val wrongAttempts: Int = 0,
    val wrongFeedbackToken: Long = 0L,
    val wrongMessage: String? = null,
    val showHintDialog: Boolean = false,
    val isCampaignComplete: Boolean = false,
    val errorMessage: String? = null
)
