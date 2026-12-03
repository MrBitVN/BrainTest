package com.mindtwist.game.domain.engine

sealed interface PuzzleResult {
    data class Correct(val message: String? = null) : PuzzleResult
    data class Wrong(val reason: String? = null) : PuzzleResult
    data class Progress(val state: Map<String, Any?> = emptyMap()) : PuzzleResult
}
