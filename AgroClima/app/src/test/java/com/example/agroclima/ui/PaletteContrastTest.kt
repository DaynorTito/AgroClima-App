package com.example.agroclima.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class PaletteContrastTest {
    @Test
    fun lightAndDarkPaletteMeetsDocumentedContrastThresholds() {
        val light = readColors("src/main/res/values/colors.xml")
        val dark = readColors("src/main/res/values-night/colors.xml")

        assertContrastAtLeast(
            light["on_primary_container"]!!,
            light["primary_container"]!!,
            4.5
        )
        assertContrastAtLeast(
            light["primary_text"]!!,
            light["surface"]!!,
            4.5
        )
        assertContrastAtLeast(
            light["on_surface"]!!,
            light["surface"]!!,
            4.5
        )
        assertContrastAtLeast(
            light["outline"]!!,
            light["surface"]!!,
            3.0
        )
        assertContrastAtLeast(
            dark["on_primary"]!!,
            dark["primary"]!!,
            4.5
        )
        assertContrastAtLeast(
            dark["on_surface"]!!,
            dark["surface"]!!,
            4.5
        )
        assertContrastAtLeast(
            dark["outline"]!!,
            dark["surface"]!!,
            3.0
        )

        val brandContrast = contrast(light["on_primary"]!!, light["primary"]!!)
        assertTrue("Open contrast decision OD-002-1", brandContrast >= 4.0)

        listOf(
            "status_healthy",
            "status_monitoring",
            "status_warning",
            "status_emergency"
        ).forEach { name ->
            assertContrastAtLeast(
                light[name]!!,
                light["surface"]!!,
                3.0
            )
        }
    }

    @Test
    fun accessibilityDimensionsMeetMinimumTouchTargetAndTextSize() {
        val dimens = readDimens("src/main/res/values/dimens.xml")

        assertEquals("48dp", dimens["minimum_touch_target"])
        assertEquals("48dp", dimens["button_height"])
        assertTrue(dpToInt(dimens["minimum_touch_target"]!!) >= 48)
        assertTrue(dpToInt(dimens["button_height"]!!) >= 48)
    }

    private fun readColors(relativePath: String): Map<String, String> {
        val file = resourceFile(relativePath)
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        val nodes = document.getElementsByTagName("color")
        return buildMap {
            for (index in 0 until nodes.length) {
                val node = nodes.item(index)
                put(
                    node.attributes.getNamedItem("name").nodeValue,
                    node.textContent
                )
            }
        }
    }

    private fun readDimens(relativePath: String): Map<String, String> {
        val file = resourceFile(relativePath)
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(file)
        val nodes = document.getElementsByTagName("dimen")
        return buildMap {
            for (index in 0 until nodes.length) {
                val node = nodes.item(index)
                put(
                    node.attributes.getNamedItem("name").nodeValue,
                    node.textContent
                )
            }
        }
    }

    private fun assertContrastAtLeast(
        foreground: String,
        background: String,
        minimum: Double
    ) {
        assertTrue(
            "Expected contrast >= $minimum but was ${contrast(foreground, background)}",
            contrast(foreground, background) >= minimum
        )
    }

    private fun contrast(foreground: String, background: String): Double {
        val foregroundLuminance = relativeLuminance(foreground)
        val backgroundLuminance = relativeLuminance(background)
        val lighter = maxOf(foregroundLuminance, backgroundLuminance)
        val darker = minOf(foregroundLuminance, backgroundLuminance)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: String): Double {
        val hex = color.removePrefix("#")
        val red = hex.substring(0, 2).toInt(16) / 255.0
        val green = hex.substring(2, 4).toInt(16) / 255.0
        val blue = hex.substring(4, 6).toInt(16) / 255.0
        fun channel(value: Double): Double =
            if (value <= 0.04045) value / 12.92
            else Math.pow((value + 0.055) / 1.055, 2.4)

        return 0.2126 * channel(red) +
            0.7152 * channel(green) +
            0.0722 * channel(blue)
    }

    private fun dpToInt(value: String): Int =
        value.removeSuffix("dp").toInt()

    private fun resourceFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app", relativePath),
            File("AgroClima/app", relativePath)
        )
        return candidates.firstOrNull(File::isFile)
            ?: throw IllegalStateException("Missing resource file: $relativePath")
    }
}
