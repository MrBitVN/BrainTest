package com.mindtwist.game

import com.mindtwist.game.data.model.UserProgress
import com.mindtwist.game.data.repository.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BulbEconomyTest {

    private class FakeProgressRepository : ProgressRepository {
        private val state = MutableStateFlow(UserProgress())
        override val progressFlow: Flow<UserProgress> = state.asStateFlow()

        override suspend fun getProgress(): UserProgress = state.value

        override suspend fun setCurrentLevelId(levelId: Int) {
            val clamped = levelId.coerceAtLeast(1)
            val cur = state.value
            state.value = cur.copy(
                currentLevelId = clamped,
                highestUnlockedLevelId = maxOf(cur.highestUnlockedLevelId, clamped)
            )
        }

        override suspend fun markLevelSolved(levelId: Int, nextLevelId: Int?) {
            val cur = state.value
            val unlockTarget = nextLevelId ?: levelId
            state.value = cur.copy(
                solvedLevelIds = cur.solvedLevelIds + levelId,
                highestUnlockedLevelId = maxOf(cur.highestUnlockedLevelId, unlockTarget)
            )
        }

        override suspend fun unlockHintTier(levelId: Int, targetTier: Int, cost: Int): Boolean {
            val cur = state.value
            if (cur.hintTierFor(levelId) >= targetTier) return true
            if (cur.bulbs < cost) return false
            state.value = cur.copy(
                bulbs = cur.bulbs - cost,
                hintsUsedByLevel = cur.hintsUsedByLevel + (levelId to targetTier)
            )
            return true
        }

        override suspend fun skipLevel(levelId: Int, nextLevelId: Int?, cost: Int): Boolean {
            val cur = state.value
            if (cur.bulbs < cost) return false
            val unlockTarget = nextLevelId ?: levelId
            state.value = cur.copy(
                bulbs = cur.bulbs - cost,
                highestUnlockedLevelId = maxOf(cur.highestUnlockedLevelId, unlockTarget),
                currentLevelId = nextLevelId ?: cur.currentLevelId
            )
            return true
        }

        override suspend fun addBulbs(amount: Int) {
            if (amount <= 0) return
            val cur = state.value
            state.value = cur.copy(bulbs = cur.bulbs + amount)
        }

        override suspend fun setSoundEnabled(enabled: Boolean) {
            state.value = state.value.copy(soundEnabled = enabled)
        }

        override suspend fun setVibrationEnabled(enabled: Boolean) {
            state.value = state.value.copy(vibrationEnabled = enabled)
        }

        override suspend fun setRemoveAds(enabled: Boolean) {
            state.value = state.value.copy(removeAds = enabled)
        }

        override suspend fun resetProgress() {
            state.value = UserProgress()
        }
    }

    @Test
    fun `starts with 3 bulbs and deducts 1 per hint tier without double charging`() = runBlocking {
        val repo = FakeProgressRepository()
        assertEquals(3, repo.getProgress().bulbs)

        assertTrue(repo.unlockHintTier(levelId = 1, targetTier = 1, cost = 1))
        assertEquals(2, repo.getProgress().bulbs)
        assertEquals(1, repo.getProgress().hintTierFor(1))

        // Re-requesting tier 1 should not charge again
        assertTrue(repo.unlockHintTier(levelId = 1, targetTier = 1, cost = 1))
        assertEquals(2, repo.getProgress().bulbs)

        // Unlocking tier 2 charges 1 bulb
        assertTrue(repo.unlockHintTier(levelId = 1, targetTier = 2, cost = 1))
        assertEquals(1, repo.getProgress().bulbs)
        assertEquals(2, repo.getProgress().hintTierFor(1))
    }

    @Test
    fun `skip level deducts 1 bulb, unlocks next level, and fails when bulbs are 0`() = runBlocking {
        val repo = FakeProgressRepository()
        assertTrue(repo.skipLevel(levelId = 1, nextLevelId = 2, cost = 1))
        assertEquals(2, repo.getProgress().bulbs)
        assertEquals(2, repo.getProgress().highestUnlockedLevelId)

        assertTrue(repo.skipLevel(levelId = 2, nextLevelId = 3, cost = 1))
        assertTrue(repo.skipLevel(levelId = 3, nextLevelId = 4, cost = 1))
        assertEquals(0, repo.getProgress().bulbs)

        assertFalse(repo.skipLevel(levelId = 4, nextLevelId = 5, cost = 1))
        assertFalse(repo.unlockHintTier(levelId = 4, targetTier = 1, cost = 1))

        repo.addBulbs(1)
        assertEquals(1, repo.getProgress().bulbs)
    }

    @Test
    fun `markLevelSolved persists solved id and unlocks next level`() = runBlocking {
        val repo = FakeProgressRepository()
        repo.markLevelSolved(levelId = 1, nextLevelId = 2)
        val p = repo.getProgress()
        assertTrue(1 in p.solvedLevelIds)
        assertTrue(p.isLevelUnlocked(2))
        assertFalse(p.isLevelUnlocked(3))
    }
}
