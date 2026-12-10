package com.example.agroclima.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isSelected
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import androidx.navigation.fragment.NavHostFragment
import com.example.agroclima.AgroClimaApp
import com.example.agroclima.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivityShellTest {
    @Test
    fun placeholderFlowShowsRootChromeAndPreservesTabAfterRecreation() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(GONE)))
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.homeFragment)
            }
            onView(withId(R.id.bottom_nav)).check(matches(isDisplayed()))
            onView(withId(R.id.homeFragment)).check(matches(isDisplayed()))

            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.cropsFragment)
            }
            onView(withId(R.id.toolbar)).check(matches(isDisplayed()))
            onView(withId(R.id.cropsFragment)).check(matches(isSelected()))

            scenario.recreate()

            onView(withId(R.id.cropsFragment)).check(matches(isSelected()))
        } finally {
            scenario.close()
        }
    }

    @Test
    fun backFromNonHomeRootReturnsHomeAndBackFromHomeFinishes() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.alertsFragment)
            }

            pressBack()

            scenario.onActivity { assertTrue(it.isFinishing.not()) }

            scenario.onActivity {
                it.onBackPressedDispatcher.onBackPressed()
                assertTrue(it.isFinishing)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun sessionExpiryClearsNavigationAndShowsMessage() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.homeFragment)
            }
            onView(withId(R.id.bottom_nav)).check(matches(isDisplayed()))

            scenario.onActivity { activity ->
                val app = activity.application as AgroClimaApp
                runBlocking {
                    app.appContainer.sessionManager.saveToken("test-session-token")
                    app.appContainer.sessionManager.invalidate()
                }
            }

            onView(withId(R.id.login_button)).check(matches(isDisplayed()))
            onView(withText(R.string.session_expired)).check(matches(isDisplayed()))
            onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(GONE)))
        } finally {
            scenario.close()
        }
    }
}
