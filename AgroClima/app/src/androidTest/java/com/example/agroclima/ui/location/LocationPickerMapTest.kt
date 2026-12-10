package com.example.agroclima.ui.location

import android.os.Bundle
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.example.agroclima.R
import com.example.agroclima.ui.MainActivity
import org.junit.Test

class LocationPickerMapTest {
    @Test
    fun locationPickerOpensMapContainerAndAttribution() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            val args = Bundle().apply {
                putString("mode", "REGISTER")
            }
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.registration_graph)
                navHost.navController.navigate(R.id.action_register_to_location, args)
            }

            onView(withId(R.id.map_container)).check(matches(isDisplayed()))
            onView(withId(R.id.map_attribution)).check(matches(isDisplayed()))
        } finally {
            scenario.close()
        }
    }

    @Test
    fun cropLocationModeUsesCropTitleAndConfirmLabel() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            val args = Bundle().apply {
                putString("mode", "CROP_PICK")
            }
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.locationFragment, args)
            }

            onView(withText(R.string.location_title_crop)).check(matches(isDisplayed()))
            onView(withId(R.id.confirm_button))
                .check(matches(withText(R.string.location_confirm_crop)))
        } finally {
            scenario.close()
        }
    }

    @Test
    fun profileLocationModeUsesProfileTitleAndConfirmLabel() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            val args = Bundle().apply {
                putString("mode", "PROFILE_CHANGE")
            }
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.locationFragment, args)
            }

            onView(withText(R.string.location_title_profile)).check(matches(isDisplayed()))
            onView(withId(R.id.confirm_button))
                .check(matches(withText(R.string.location_confirm_profile)))
        } finally {
            scenario.close()
        }
    }
}
