package com.example.agroclima.data.local.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferenceKeys {
    val themeMode = stringPreferencesKey("theme_mode")
    val alertsEnabled = booleanPreferencesKey("alerts_enabled")
    val preferencesDirty = booleanPreferencesKey("prefs_dirty")
}
