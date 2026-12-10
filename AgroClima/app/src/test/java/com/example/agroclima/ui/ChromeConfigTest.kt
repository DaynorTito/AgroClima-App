package com.example.agroclima.ui

import com.example.agroclima.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeConfigTest {
    @Test
    fun authenticationDestinationsHideToolbarAndBottomBar() {
        listOf(
            R.id.splashFragment,
            R.id.welcomeFragment,
            R.id.loginFragment
        ).forEach { destinationId ->
            val chrome = ChromeConfig.forDestination(destinationId)
            assertFalse(chrome.toolbarVisible)
            assertFalse(chrome.backArrowVisible)
            assertFalse(chrome.bottomBarVisible)
        }
    }

    @Test
    fun rootDestinationsKeepToolbarAndBottomBar() {
        listOf(
            R.id.homeFragment,
            R.id.cropsFragment,
            R.id.alertsFragment,
            R.id.profileFragment
        ).forEach { destinationId ->
            val chrome = ChromeConfig.forDestination(destinationId)
            assertTrue(chrome.toolbarVisible)
            assertTrue(chrome.bottomBarVisible)
        }
    }
}
