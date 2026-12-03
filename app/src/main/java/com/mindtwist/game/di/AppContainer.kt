package com.mindtwist.game.di

import android.content.Context
import com.mindtwist.game.BuildConfig
import com.mindtwist.game.data.repository.DataStoreProgressRepository
import com.mindtwist.game.data.repository.ProgressRepository
import com.mindtwist.game.data.repository.PuzzleRepository
import com.mindtwist.game.domain.audio.SoundHapticsManager
import com.mindtwist.game.domain.engine.HandlerRegistry
import com.mindtwist.game.domain.monetization.AdMobAdsService
import com.mindtwist.game.domain.monetization.AdsService
import com.mindtwist.game.domain.monetization.BillingService
import com.mindtwist.game.domain.monetization.ConsentService
import com.mindtwist.game.domain.monetization.FakeAdsService
import com.mindtwist.game.domain.monetization.FakeBillingService
import com.mindtwist.game.domain.monetization.FakeConsentService
import com.mindtwist.game.domain.monetization.PlayBillingService
import com.mindtwist.game.domain.monetization.UmpConsentService

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val puzzleRepository: PuzzleRepository = PuzzleRepository(appContext)
    val progressRepository: ProgressRepository = DataStoreProgressRepository(appContext)
    val handlerRegistry: HandlerRegistry = HandlerRegistry()
    val soundHapticsManager: SoundHapticsManager = SoundHapticsManager(appContext, progressRepository)

    val adsService: AdsService = if (BuildConfig.DEBUG) {
        FakeAdsService()
    } else {
        AdMobAdsService(appContext)
    }

    val billingService: BillingService = if (BuildConfig.DEBUG) {
        FakeBillingService(progressRepository)
    } else {
        PlayBillingService(appContext, progressRepository)
    }

    val consentService: ConsentService = if (BuildConfig.DEBUG) {
        FakeConsentService()
    } else {
        UmpConsentService()
    }
}
