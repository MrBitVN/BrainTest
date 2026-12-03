package com.mindtwist.game.domain.monetization

import android.app.Activity
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

interface ConsentService {
    fun requestConsentIfRequired(activity: Activity, onComplete: () -> Unit)
}

class FakeConsentService : ConsentService {
    override fun requestConsentIfRequired(activity: Activity, onComplete: () -> Unit) {
        onComplete()
    }
}

class UmpConsentService : ConsentService {
    override fun requestConsentIfRequired(activity: Activity, onComplete: () -> Unit) {
        val params = ConsentRequestParameters.Builder().build()
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    onComplete()
                }
            },
            {
                // Offline or error: proceed gracefully without blocking the offline game
                onComplete()
            }
        )
    }
}
