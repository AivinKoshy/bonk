package com.bonk.app

import android.app.Application

class BonkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: BonkApp
            private set
    }
}
