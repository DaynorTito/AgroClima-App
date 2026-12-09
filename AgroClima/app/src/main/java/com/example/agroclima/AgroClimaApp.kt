package com.example.agroclima

import android.app.Application
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import com.example.agroclima.di.AppContainer
import com.example.agroclima.data.dataStore
import com.example.agroclima.data.repository.ThemeMode
import com.example.agroclima.data.repository.ThemePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

class AgroClimaApp : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        applyStoredTheme()
        appContainer = AppContainer(this)
        instance = this
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (appContainer.alertPreferencesRepository.isDirty()) {
                    appContainer.preferenceSyncScheduler.enqueue()
                }
            } catch (exception: IOException) {
                Log.e(TAG, "Pending alert preferences could not be checked.")
            }
        }
    }

    private fun applyStoredTheme() {
        val savedMode = runBlocking {
            try {
                withTimeoutOrNull(THEME_READ_TIMEOUT_MILLIS) {
                    ThemePreferencesRepository(dataStore).readThemeMode()
                } ?: ThemeMode.SYSTEM
            } catch (exception: IOException) {
                Log.e(TAG, "The saved theme could not be read.")
                ThemeMode.SYSTEM
            }
        }
        AppCompatDelegate.setDefaultNightMode(
            when (savedMode) {
                ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }

    companion object {
        private const val THEME_READ_TIMEOUT_MILLIS = 200L
        private const val TAG = "AgroClimaApp"

        lateinit var instance: AgroClimaApp
            private set
    }
}
