package com.example.agroclima.ui

import android.app.UiModeManager
import android.content.Context
import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.example.agroclima.ui.common.DebugGalleryActivity
import org.junit.Test
import java.io.File

class DebugGalleryActivityTest {
    @Test
    fun capturesLightAndDarkGalleryScreenshots() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
        uiModeManager.setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
        ActivityScenario.launch(DebugGalleryActivity::class.java).use {
            instrumentation.waitForIdleSync()
            Thread.sleep(500)
            val screenshot = instrumentation.uiAutomation.takeScreenshot()
            val lightFile = checkNotNull(context.externalCacheDir).resolve("debug_gallery_light.png")
            lightFile.outputStream().use { output ->
                screenshot.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }

        uiModeManager.setApplicationNightMode(UiModeManager.MODE_NIGHT_YES)
        ActivityScenario.launch(DebugGalleryActivity::class.java).use {
            instrumentation.waitForIdleSync()
            Thread.sleep(500)
            val screenshot = instrumentation.uiAutomation.takeScreenshot()
            val darkFile = checkNotNull(context.externalCacheDir).resolve("debug_gallery_dark.png")
            darkFile.outputStream().use { output ->
                screenshot.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }
}
