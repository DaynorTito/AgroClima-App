package com.example.agroclima.data.session

import com.example.agroclima.core.FeatureFlags
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionHooksTest {
    @Test
    fun featureFlagsDisableOutOfScopeFlowsByDefault() {
        assertFalse(FeatureFlags.PASSWORD_RECOVERY)
        assertFalse(FeatureFlags.PUSH)
    }

    @Test
    fun postLoginHooksContinueAfterFailure() = runBlocking {
        val hooks = SessionHooks { _, _, _ -> Unit }
        val executed = mutableListOf<String>()
        hooks.postLogin += PostLoginHook {
            executed += "first"
        }
        hooks.postLogin += PostLoginHook {
            executed += "failed"
            throw IllegalStateException("expected failure")
        }
        hooks.postLogin += PostLoginHook {
            executed += "last"
        }

        hooks.runPostLoginHooks()

        assertTrue(executed.containsAll(listOf("first", "failed", "last")))
    }

    @Test
    fun logoutHooksAndCleanersContinueAfterFailures() = runBlocking {
        val hooks = SessionHooks { _, _, _ -> Unit }
        val executed = mutableListOf<String>()
        hooks.logout += LogoutHook {
            executed += "logout-first"
        }
        hooks.logout += LogoutHook {
            executed += "logout-failed"
            throw IllegalStateException("expected failure")
        }
        hooks.logout += LogoutHook {
            executed += "logout-last"
        }
        hooks.localDataCleaners += LocalDataCleaner {
            executed += "cleaner-first"
        }
        hooks.localDataCleaners += LocalDataCleaner {
            executed += "cleaner-failed"
            throw IllegalStateException("expected failure")
        }
        hooks.localDataCleaners += LocalDataCleaner {
            executed += "cleaner-last"
        }

        hooks.runLogoutHooks()
        hooks.runLocalDataCleaners()

        assertTrue(executed.containsAll(
            listOf(
                "logout-first",
                "logout-failed",
                "logout-last",
                "cleaner-first",
                "cleaner-failed",
                "cleaner-last"
            )
        ))
    }
}
