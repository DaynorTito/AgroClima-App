package com.example.agroclima.ui.auth

import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import com.example.agroclima.R
import com.example.agroclima.ui.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeFragmentTest {
    @Test
    fun welcomeButtonsNavigateAndBackExits() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.welcomeFragment)
            }

            onView(withId(R.id.login_button)).check(matches(isDisplayed()))
            onView(withId(R.id.sign_up_button)).check(matches(isDisplayed()))
            onView(withId(R.id.toolbar)).check(matches(withEffectiveVisibility(GONE)))
            onView(withId(R.id.bottom_nav)).check(matches(withEffectiveVisibility(GONE)))

            onView(withId(R.id.login_button)).perform(click())
            onView(withId(R.id.login_title)).check(matches(isDisplayed()))

            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.welcomeFragment)
            }

            onView(withId(R.id.sign_up_button)).perform(click())
            onView(withId(R.id.register_title)).check(matches(isDisplayed()))

            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.welcomeFragment)
            }

            scenario.onActivity { activity ->
                activity.onBackPressedDispatcher.onBackPressed()
                assertTrue(activity.isFinishing)
            }
        } finally {
            scenario.close()
        }
    }
}
