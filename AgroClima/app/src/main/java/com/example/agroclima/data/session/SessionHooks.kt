package com.example.agroclima.data.session

import android.util.Log
import kotlinx.coroutines.CancellationException

fun interface PostLoginHook {
    suspend fun onLogin()
}

fun interface LogoutHook {
    suspend fun onLogout()
}

fun interface LocalDataCleaner {
    suspend fun clear()
}

class SessionHooks(
    private val logError: (tag: String, message: String, throwable: Throwable) -> Unit =
        { tag, message, throwable -> Log.e(tag, message, throwable) }
) {
    val postLogin = mutableListOf<PostLoginHook>()
    val logout = mutableListOf<LogoutHook>()
    val localDataCleaners = mutableListOf<LocalDataCleaner>()

    suspend fun runPostLoginHooks() {
        postLogin.forEach { hook ->
            try {
                hook.onLogin()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                logError(TAG, "A post-login hook failed.", exception)
            }
        }
    }

    suspend fun runLogoutHooks() {
        logout.forEach { hook ->
            try {
                hook.onLogout()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                logError(TAG, "A logout hook failed.", exception)
            }
        }
    }

    suspend fun runLocalDataCleaners() {
        localDataCleaners.forEach { cleaner ->
            try {
                cleaner.clear()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                logError(TAG, "A local data cleaner failed.", exception)
            }
        }
    }

    private companion object {
        const val TAG = "AgroClimaSession"
    }
}
