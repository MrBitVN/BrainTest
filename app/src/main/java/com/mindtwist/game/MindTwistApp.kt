package com.mindtwist.game

import android.app.Application
import com.mindtwist.game.di.AppContainer

class MindTwistApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
