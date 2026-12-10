package com.example.agroclima.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.example.agroclima.data.local.preferences.PreferenceKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ThemePreferencesRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()
    private val dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun cancelDataStoreScope() {
        dataStoreScope.cancel()
    }

    @Test
    fun themeModeDefaultsToSystemAndPersistsAcrossRepositoryReads() = runBlocking {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { temporaryFolder.root.resolve("theme.preferences_pb") }
        )
        val repository = ThemePreferencesRepository(dataStore)

        assertEquals(ThemeMode.SYSTEM, repository.readThemeMode())

        repository.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, repository.themeMode.first())
        assertEquals(ThemeMode.DARK, repository.readThemeMode())
    }

    @Test
    fun unknownThemeValueFallsBackToSystem() = runBlocking {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { temporaryFolder.root.resolve("unknown-theme.preferences_pb") }
        )
        dataStore.edit { it[PreferenceKeys.themeMode] = "unexpected" }

        assertEquals(ThemeMode.SYSTEM, ThemePreferencesRepository(dataStore).readThemeMode())
    }
}
