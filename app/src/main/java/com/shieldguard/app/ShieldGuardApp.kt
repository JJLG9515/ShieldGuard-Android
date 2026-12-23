package com.shieldguard.app

import android.app.Application
import com.shieldguard.app.di.AppContainer

class ShieldGuardApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
