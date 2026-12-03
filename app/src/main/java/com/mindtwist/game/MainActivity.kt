package com.mindtwist.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mindtwist.game.ui.navigation.MindTwistNavHost
import com.mindtwist.game.ui.theme.MindTwistTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as MindTwistApp).container
        appContainer.billingService.start()
        appContainer.consentService.requestConsentIfRequired(this) {
            appContainer.adsService.initialize()
        }
        setContent {
            MindTwistTheme {
                MindTwistNavHost(appContainer = appContainer)
            }
        }
    }
}
