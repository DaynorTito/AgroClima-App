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
            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_splash)))
            onView(withId(R.id.placeholder_title)).check(matches(isDisplayed()))
            onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(GONE)))
            onView(withId(R.id.placeholder_action)).perform(click())
            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_welcome)))

            onView(withId(R.id.placeholder_action)).perform(click())
            onView(withId(R.id.bottom_nav)).check(matches(isDisplayed()))
            onView(withId(R.id.homeFragment)).check(matches(isDisplayed()))

            onView(withId(R.id.cropsFragment)).perform(click())
            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_crops)))
            onView(withId(R.id.toolbar)).check(matches(isDisplayed()))
            onView(withId(R.id.cropsFragment)).check(matches(isSelected()))

            scenario.recreate()

            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_crops)))
            onView(withId(R.id.cropsFragment)).check(matches(isSelected()))
        } finally {
            scenario.close()
        }
    }

    @Test
    fun backFromNonHomeRootReturnsHomeAndBackFromHomeFinishes() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            onView(withId(R.id.placeholder_action)).perform(click())
            onView(withId(R.id.placeholder_action)).perform(click())
            onView(withId(R.id.alertsFragment)).perform(click())
            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_alerts)))

            pressBack()

            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_home)))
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
            onView(withId(R.id.placeholder_action)).perform(click())
            onView(withId(R.id.placeholder_action)).perform(click())
            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_home)))

            scenario.onActivity { activity ->
                val app = activity.application as AgroClimaApp
                runBlocking {
                    app.appContainer.sessionManager.saveToken("test-session-token")
                    app.appContainer.sessionManager.invalidate()
                }
            }

            onView(withId(R.id.placeholder_title))
                .check(matches(withText(R.string.nav_welcome)))
            onView(withText(R.string.session_expired)).check(matches(isDisplayed()))
            onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(GONE)))
        } finally {
            scenario.close()
        }
    }
}
