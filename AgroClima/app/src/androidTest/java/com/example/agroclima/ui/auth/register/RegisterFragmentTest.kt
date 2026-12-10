package com.example.agroclima.ui.auth.register

import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isChecked
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.isNotChecked
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import com.example.agroclima.R
import com.example.agroclima.ui.MainActivity
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Test

class RegisterFragmentTest {
    @Test
    fun registrationFormDefaultsAndNavigation() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.registration_graph)
            }

            onView(withId(R.id.alerts_checkbox)).check(matches(isChecked()))
            onView(withId(R.id.password_recovery_helper))
                .check(matches(withEffectiveVisibility(GONE)))
            onView(withId(R.id.continue_button)).check(matches(not(isEnabled())))

            onView(withId(R.id.first_name_input)).perform(replaceText("Ana"))
            onView(withId(R.id.last_name_input)).perform(replaceText("Farmer"))
            onView(withId(R.id.identifier_input)).perform(replaceText("farmer01"))
            onView(withId(R.id.password_input)).perform(replaceText("Abcdef1!"))
            onView(withId(R.id.confirmation_input)).perform(replaceText("Abcdef1!"))
            onView(withId(R.id.continue_button)).check(matches(isEnabled()))

            onView(withId(R.id.alerts_checkbox)).perform(click())
            onView(withId(R.id.alerts_checkbox)).check(matches(isNotChecked()))

            onView(withId(R.id.continue_button)).perform(click())
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                assertEquals(R.id.locationFragment, navHost.navController.currentDestination?.id)
            }
        } finally {
            scenario.close()
        }
    }

    @Test
    fun backFromLocationKeepsFormAndLeavingGraphDiscardsIt() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.registration_graph)
            }

            onView(withId(R.id.first_name_input)).perform(replaceText("Ana"))
            onView(withId(R.id.last_name_input)).perform(replaceText("Farmer"))
            onView(withId(R.id.identifier_input)).perform(replaceText("farmer01"))
            onView(withId(R.id.password_input)).perform(replaceText("Abcdef1!"))
            onView(withId(R.id.confirmation_input)).perform(replaceText("Abcdef1!"))
            onView(withId(R.id.continue_button)).perform(click())

            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                assertEquals(true, navHost.navController.popBackStack())
                assertEquals(R.id.registerFragment, navHost.navController.currentDestination?.id)
            }
            onView(withId(R.id.first_name_input)).check(matches(withText("Ana")))

            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                assertEquals(true, navHost.navController.popBackStack())
            }
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.registration_graph)
            }
            onView(withId(R.id.first_name_input)).check(matches(withText("")))
        } finally {
            scenario.close()
        }
    }
}
