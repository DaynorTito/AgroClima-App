package com.example.agroclima

import android.app.Application
import com.example.agroclima.di.AppContainer

class AgroClimaApp : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        instance = this
    }

    companion object {
        lateinit var instance: AgroClimaApp
            private set
    }
}
