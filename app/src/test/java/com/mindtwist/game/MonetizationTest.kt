package com.mindtwist.game

import com.mindtwist.game.data.model.UserProgress
import com.mindtwist.game.data.repository.ProgressRepository
import com.mindtwist.game.domain.monetization.AdConfig
import com.mindtwist.game.domain.monetization.AdShowResult
import com.mindtwist.game.domain.monetization.FakeAdsService
import com.mindtwist.game.domain.monetization.FakeBillingService
import com.mindtwist.game.domain.monetization.InterstitialPacer
import com.mindtwist.game.domain.monetization.PurchaseOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonetizationTest {

    private class InMemoryProgressRepository : ProgressRepository {
        private val state = MutableStateFlow(UserProgress())
        override val progressFlow: Flow<UserProgress> = state.asStateFlow()
        override suspend fun getProgress(): UserProgress = state.value
        override suspend fun setCurrentLevelId(levelId: Int) {
            state.value = state.value.copy(currentLevelId = levelId)
        }
        override suspend fun markLevelSolved(levelId: Int, nextLevelId: Int?) = Unit
        override suspend fun unlockHintTier(levelId: Int, targetTier: Int, cost: Int) = false
        override suspend fun skipLevel(levelId: Int, nextLevelId: Int?, cost: Int) = false
        override suspend fun addBulbs(amount: Int) {
            state.value = state.value.copy(bulbs = state.value.bulbs + amount)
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
    fun `interstitial pacer enforces min level, interval, removeAds, and 60s cooldown`() {
        var now = 100_000L
        val pacer = InterstitialPacer { now }

        // Never on first 3 levels
        assertFalse(pacer.shouldShow(levelId = 3, totalSolvedCount = 3, removeAds = false))
        // Never when removeAds is true
        assertFalse(pacer.shouldShow(levelId = 6, totalSolvedCount = 6, removeAds = true))
        // Only every 3 solved levels
        assertFalse(pacer.shouldShow(levelId = 4, totalSolvedCount = 4, removeAds = false))
        assertTrue(pacer.shouldShow(levelId = 6, totalSolvedCount = 6, removeAds = false))

        pacer.recordShown()
        now += 30_000L
        assertFalse(pacer.shouldShow(levelId = 9, totalSolvedCount = 9, removeAds = false))

        now += 31_000L
        assertTrue(pacer.shouldShow(levelId = 9, totalSolvedCount = 9, removeAds = false))
    }

    @Test
    fun `fake ads service grants reward only when online and handles offline gracefully`() {
        val ads = FakeAdsService()
        var rewarded = 0
        var lastResult: AdShowResult? = null

        ads.showRewardedAd(null, onRewardEarned = { rewarded++ }, onFinished = { lastResult = it })
        assertEquals(1, rewarded)
        assertTrue(lastResult is AdShowResult.Shown)

        ads.simulateOffline = true
        ads.showRewardedAd(null, onRewardEarned = { rewarded++ }, onFinished = { lastResult = it })
        assertEquals(1, rewarded)
        assertTrue(lastResult is AdShowResult.Unavailable)
    }

    @Test
    fun `fake billing service updates entitlements for all 3 products and restores`() = runBlocking {
        val repo = InMemoryProgressRepository()
        val billing = FakeBillingService(repo)

        assertTrue(billing.purchase(null, AdConfig.PRODUCT_BULBS_10) is PurchaseOutcome.Success)
        assertEquals(13, repo.getProgress().bulbs)

        assertTrue(billing.purchase(null, AdConfig.PRODUCT_BULBS_30) is PurchaseOutcome.Success)
        assertEquals(43, repo.getProgress().bulbs)

        assertFalse(repo.getProgress().removeAds)
        assertTrue(billing.purchase(null, AdConfig.PRODUCT_REMOVE_ADS) is PurchaseOutcome.Success)
        assertTrue(repo.getProgress().removeAds)
        assertTrue(billing.restorePurchases() is PurchaseOutcome.Success)
    }
}
