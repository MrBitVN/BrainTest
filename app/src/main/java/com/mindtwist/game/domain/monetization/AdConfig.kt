package com.mindtwist.game.domain.monetization

/**
 * AdMob & Play Billing product configuration.
 * All AdMob IDs below are Google's official TEST IDs.
 */
object AdConfig {
    // TODO: Replace with production AdMob unit IDs before release.
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    // TODO: Configure these exact product IDs in Google Play Console.
    const val PRODUCT_REMOVE_ADS = "mindtwist_remove_ads"
    const val PRODUCT_BULBS_10 = "mindtwist_bulbs_10"
    const val PRODUCT_BULBS_30 = "mindtwist_bulbs_30"

    const val INTERSTITIAL_EVERY_N_LEVELS = 3
    const val INTERSTITIAL_MIN_LEVEL = 4 // Never on the first 3 levels
    const val INTERSTITIAL_COOLDOWN_MS = 60_000L
}
