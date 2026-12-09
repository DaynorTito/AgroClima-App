package com.example.agroclima.ui

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.agroclima.R
import com.google.android.material.color.MaterialColors
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeColorTest {
    @Test
    fun themeResolvesColorTokensInLightAndDarkModes() {
        assertThemeColor(
            Configuration.UI_MODE_NIGHT_NO,
            R.color.primary,
            androidx.appcompat.R.attr.colorPrimary
        )
        assertThemeColor(
            Configuration.UI_MODE_NIGHT_YES,
            R.color.primary,
            androidx.appcompat.R.attr.colorPrimary
        )
        assertThemeColor(
            Configuration.UI_MODE_NIGHT_NO,
            R.color.status_emergency,
            R.attr.colorStatusEmergency
        )
        assertThemeColor(
            Configuration.UI_MODE_NIGHT_YES,
            R.color.status_emergency,
            R.attr.colorStatusEmergency
        )
    }

    private fun assertThemeColor(nightMode: Int, colorRes: Int, attribute: Int) {
        val applicationContext = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(applicationContext.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
        }
        val configuredContext =
            applicationContext.createConfigurationContext(configuration)
        val themedContext = ContextThemeWrapper(configuredContext, R.style.Theme_AgroClima)

        assertEquals(
            ContextCompat.getColor(themedContext, colorRes),
            MaterialColors.getColor(themedContext, attribute, 0)
        )
    }
}
