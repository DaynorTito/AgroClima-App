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
        hooks.postLogin.add(PostLoginHook {
            executed.add("first")
            Unit
        })
        hooks.postLogin.add(PostLoginHook {
            executed.add("failed")
            throw IllegalStateException("expected failure")
        })
        hooks.postLogin.add(PostLoginHook {
            executed.add("last")
            Unit
        })

        hooks.runPostLoginHooks()

        assertTrue(executed.containsAll(listOf("first", "failed", "last")))
    }

    @Test
    fun logoutHooksAndCleanersContinueAfterFailures() = runBlocking {
        val hooks = SessionHooks { _, _, _ -> Unit }
        val executed = mutableListOf<String>()
        hooks.logout.add(LogoutHook {
            executed.add("logout-first")
            Unit
        })
        hooks.logout.add(LogoutHook {
            executed.add("logout-failed")
            throw IllegalStateException("expected failure")
        })
        hooks.logout.add(LogoutHook {
            executed.add("logout-last")
            Unit
        })
        hooks.localDataCleaners.add(LocalDataCleaner {
            executed.add("cleaner-first")
            Unit
        })
        hooks.localDataCleaners.add(LocalDataCleaner {
            executed.add("cleaner-failed")
            throw IllegalStateException("expected failure")
        })
        hooks.localDataCleaners.add(LocalDataCleaner {
            executed.add("cleaner-last")
            Unit
        })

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
