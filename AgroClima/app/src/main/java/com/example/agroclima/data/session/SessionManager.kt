package com.example.agroclima.data.session

import com.example.agroclima.data.local.session.SessionStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.atomic.AtomicBoolean

class SessionManager(
    private val sessionStore: SessionStore
) : SessionEvents {
    private val invalidated = AtomicBoolean(false)
    private val _expired = MutableSharedFlow<Unit>(replay = 1)

    override val expired = _expired.asSharedFlow()

    suspend fun saveToken(token: String) {
        sessionStore.saveToken(token)
        invalidated.set(false)
        clearExpiryEvent()
    }

    suspend fun readToken(): String? = sessionStore.readToken()

    suspend fun clear() {
        sessionStore.clear()
        invalidated.set(false)
        clearExpiryEvent()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun acknowledgeExpiry() {
        _expired.resetReplayCache()
    }

    suspend fun invalidate() {
        if (!invalidated.compareAndSet(false, true)) return

        var clearSucceeded = false
        try {
            sessionStore.clear()
            clearSucceeded = true
            _expired.emit(Unit)
        } finally {
            if (!clearSucceeded) invalidated.set(false)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun clearExpiryEvent() {
        _expired.resetReplayCache()
    }
}
