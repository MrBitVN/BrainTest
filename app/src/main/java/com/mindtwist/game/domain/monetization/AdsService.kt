package com.mindtwist.game.domain.monetization

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

sealed interface AdShowResult {
    data object Shown : AdShowResult
    data class Unavailable(val message: String = "No ad available, try later") : AdShowResult
}

interface AdsService {
    fun initialize()
    fun preloadInterstitial()
    fun preloadRewarded()
    fun showInterstitialIfReady(
        activity: Activity?,
        levelId: Int,
        totalSolvedCount: Int,
        removeAds: Boolean,
        onFinished: (AdShowResult) -> Unit = {}
    )
    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFinished: (AdShowResult) -> Unit
    )
}

/**
 * Pure pacing logic for interstitial ads (unit-testable without Android SDK).
 */
class InterstitialPacer(
    private val timeProviderMs: () -> Long = { System.currentTimeMillis() }
) {
    private var lastShownMs: Long = 0L

    fun shouldShow(levelId: Int, totalSolvedCount: Int, removeAds: Boolean): Boolean {
        if (removeAds) return false
        if (levelId < AdConfig.INTERSTITIAL_MIN_LEVEL) return false
        if (totalSolvedCount <= 0 || totalSolvedCount % AdConfig.INTERSTITIAL_EVERY_N_LEVELS != 0) {
            return false
        }
        val now = timeProviderMs()
        if (lastShownMs != 0L && (now - lastShownMs) < AdConfig.INTERSTITIAL_COOLDOWN_MS) {
            return false
        }
        return true
    }

    fun recordShown() {
        lastShownMs = timeProviderMs()
    }
}

/**
 * Offline-safe Fake AdsService for debug builds and unit tests.
 */
class FakeAdsService(
    private val pacer: InterstitialPacer = InterstitialPacer(),
    var simulateOffline: Boolean = false
) : AdsService {

    var interstitialShownCount: Int = 0
        private set
    var rewardedShownCount: Int = 0
        private set

    override fun initialize() = Unit
    override fun preloadInterstitial() = Unit
    override fun preloadRewarded() = Unit

    override fun showInterstitialIfReady(
        activity: Activity?,
        levelId: Int,
        totalSolvedCount: Int,
        removeAds: Boolean,
        onFinished: (AdShowResult) -> Unit
    ) {
        if (!pacer.shouldShow(levelId, totalSolvedCount, removeAds)) {
            onFinished(AdShowResult.Unavailable("Skipped by pacing"))
            return
        }
        if (simulateOffline) {
            onFinished(AdShowResult.Unavailable("No ad available, try later"))
            return
        }
        pacer.recordShown()
        interstitialShownCount++
        onFinished(AdShowResult.Shown)
    }

    override fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFinished: (AdShowResult) -> Unit
    ) {
        if (simulateOffline) {
            onFinished(AdShowResult.Unavailable("No ad available, try later"))
            return
        }
        rewardedShownCount++
        onRewardEarned()
        onFinished(AdShowResult.Shown)
    }
}

class AdMobAdsService(
    private val context: Context,
    private val pacer: InterstitialPacer = InterstitialPacer()
) : AdsService {

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var initialized = false

    override fun initialize() {
        if (initialized) return
        initialized = true
        MobileAds.initialize(context) {
            preloadInterstitial()
            preloadRewarded()
        }
    }

    override fun preloadInterstitial() {
        if (interstitialAd != null) return
        InterstitialAd.load(
            context,
            AdConfig.INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    override fun preloadRewarded() {
        if (rewardedAd != null) return
        RewardedAd.load(
            context,
            AdConfig.REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                }
            }
        )
    }

    override fun showInterstitialIfReady(
        activity: Activity?,
        levelId: Int,
        totalSolvedCount: Int,
        removeAds: Boolean,
        onFinished: (AdShowResult) -> Unit
    ) {
        if (!pacer.shouldShow(levelId, totalSolvedCount, removeAds)) {
            onFinished(AdShowResult.Unavailable("Skipped by pacing"))
            return
        }
        val ad = interstitialAd
        if (ad == null || activity == null) {
            preloadInterstitial()
            onFinished(AdShowResult.Unavailable("No ad available, try later"))
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preloadInterstitial()
                onFinished(AdShowResult.Shown)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                preloadInterstitial()
                onFinished(AdShowResult.Unavailable("No ad available, try later"))
            }
        }
        pacer.recordShown()
        ad.show(activity)
    }

    override fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFinished: (AdShowResult) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null || activity == null) {
            preloadRewarded()
            onFinished(AdShowResult.Unavailable("No ad available, try later"))
            return
        }

        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preloadRewarded()
                if (rewarded) {
                    onFinished(AdShowResult.Shown)
                } else {
                    onFinished(AdShowResult.Unavailable("Ad closed before reward"))
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                preloadRewarded()
                onFinished(AdShowResult.Unavailable("No ad available, try later"))
            }
        }

        ad.show(activity) {
            rewarded = true
            onRewardEarned()
        }
    }
}
