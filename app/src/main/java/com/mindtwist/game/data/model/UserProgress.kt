package com.mindtwist.game.data.model

data class UserProgress(
    val currentLevelId: Int = 1,
    val highestUnlockedLevelId: Int = 1,
    val bulbs: Int = INITIAL_BULBS,
    val solvedLevelIds: Set<Int> = emptySet(),
    val hintsUsedByLevel: Map<Int, Int> = emptyMap(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val removeAds: Boolean = false
) {
    fun hintTierFor(levelId: Int): Int = hintsUsedByLevel[levelId] ?: 0

    fun isLevelUnlocked(levelId: Int): Boolean =
        levelId <= highestUnlockedLevelId || levelId in solvedLevelIds

    companion object {
        const val INITIAL_BULBS = 3
    }
}
