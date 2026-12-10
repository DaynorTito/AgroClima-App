package com.example.agroclima.ui.auth

import android.os.Bundle
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE
import com.example.agroclima.R
import com.example.agroclima.ui.MainActivity
import org.junit.Test

class LoginFragmentTest {
    @Test
    fun loginShowsNoChromeAndPrefillsIdentifierOnce() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)

        try {
            val args = Bundle().apply {
                putString("prefillIdentifier", "farmer01")
                putBoolean("accountCreated", true)
            }
            scenario.onActivity { activity ->
                val navHost = activity.supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                navHost.navController.navigate(R.id.loginFragment, args)
            }

            onView(withId(R.id.identifier_input))
                .check(matches(withText("farmer01")))
            onView(withId(R.id.forgot_password))
                .check(matches(withEffectiveVisibility(GONE)))
            onView(withId(R.id.toolbar))
                .check(matches(withEffectiveVisibility(GONE)))
            onView(withId(R.id.bottom_nav))
                .check(matches(withEffectiveVisibility(GONE)))
            onView(withText(R.string.msg_account_created))
                .check(matches(isDisplayed()))
        } finally {
            scenario.close()
        }
    }
}
