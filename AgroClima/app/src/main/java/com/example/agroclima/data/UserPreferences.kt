package com.example.agroclima.data

import android.content.Context
import android.content.SharedPreferences
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

private const val PREFS_NAME = "agroclima_user_prefs"

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var username: String by SharedPrefDelegate(prefs, "username", "")
}

class SharedPrefDelegate<T>(
    private val prefs: SharedPreferences,
    private val key: String,
    private val defaultValue: T
) : ReadWriteProperty<Any?, T> {

    @Suppress("UNCHECKED_CAST")
    override fun getValue(thisRef: Any?, property: KProperty<*>): T = when (defaultValue) {
        is String  -> prefs.getString(key, defaultValue) as T
        is Int     -> prefs.getInt(key, defaultValue) as T
        is Long    -> prefs.getLong(key, defaultValue) as T
        is Float   -> prefs.getFloat(key, defaultValue) as T
        is Boolean -> prefs.getBoolean(key, defaultValue) as T
        else -> throw UnsupportedOperationException("Unsupported type: ${defaultValue!!::class}")
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        prefs.edit().apply {
            when (value) {
                is String  -> putString(key, value)
                is Int     -> putInt(key, value)
                is Long    -> putLong(key, value)
                is Float   -> putFloat(key, value)
                is Boolean -> putBoolean(key, value)
                else -> throw UnsupportedOperationException("Unsupported type: ${value!!::class}")
            }
        }.apply()
    }
}