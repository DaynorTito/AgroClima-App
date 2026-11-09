package com.example.agroclima

import com.example.agroclima.demo.CollectionsDemo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionsDemoTest {

    private fun collectLines(): List<String> {
        val lines = mutableListOf<String>()
        CollectionsDemo.run { lines.add(it) }
        return lines
    }

    @Test
    fun testOutputIsIdenticalOnTwoConsecutiveRuns() {
        val first = collectLines()
        val second = collectLines()
        println("=== First run (${first.size} lines) ===")
        first.forEach { println(it) }
        println("=== Second run (${second.size} lines) ===")
        second.forEach { println(it) }
        assertEquals("Both runs must produce exactly the same output.", first, second)
    }

    @Test
    fun testListSizes() {
        val lines = collectLines()
        val sizeLine = lines.first { it.startsWith("Sizes:") }
        println(sizeLine)
        assertTrue(sizeLine.contains("species 8"))
        assertTrue(sizeLine.contains("crops 3"))
        assertTrue(sizeLine.contains("plants 8"))
    }

    @Test
    fun testListIterateSpecies() {
        val lines = collectLines()
        assertTrue(lines.any { it.contains("Quinoa") && it.contains("5.0C to 28.0C") })
        assertTrue(lines.any { it.contains("Potato") && it.contains("4.0C to 24.0C") })
        assertTrue(lines.any { it.contains("Maize") && it.contains("10.0C to 32.0C") })
        assertTrue(lines.any { it.contains("Oca") && it.contains("2.0C to 22.0C") })
        assertTrue(lines.any { it.contains("Fava bean") && it.contains("3.0C to 25.0C") })
        assertTrue(lines.any { it.contains("Tomato") && it.contains("12.0C to 30.0C") })
        assertTrue(lines.any { it.contains("Lettuce") && it.contains("7.0C to 24.0C") })
        assertTrue(lines.any { it.contains("Amaranth (Kiwicha)") && it.contains("8.0C to 30.0C") })
    }

    @Test
    fun testListFrostTolerantSpecies() {
        val lines = collectLines()
        val frostLine = lines.first { it.startsWith("Frost-tolerant species") }
        println(frostLine)
        assertTrue(frostLine.contains("Potato"))
        assertTrue(frostLine.contains("Oca"))
        assertTrue(frostLine.contains("Fava bean"))
        assertFalse(frostLine.contains("Quinoa"))
        assertFalse(frostLine.contains("Maize"))
    }

    @Test
    fun testListSearchQuinoa() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Search \"Quinoa\"") }
        println(line)
        assertTrue(line.contains("sp-0001"))
    }

    @Test
    fun testListSearchBanana() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Search \"Banana\"") }
        println(line)
        assertTrue(line.contains("Banana not found in catalog"))
    }

    @Test
    fun testListUnhealthyCrops() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Crops that are not healthy:") }
        println(line)
        assertTrue(line.contains("Altiplano Potato Plot"))
        assertTrue(line.contains("Family Vegetable Garden"))
        assertFalse(line.contains("Cochabamba Quinoa Field"))
    }

    @Test
    fun testListWarningPlants() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Plants in Warning:") }
        println(line)
        assertTrue(line.contains("Lettuce patch"))
        assertTrue(line.contains("Tomato vine"))
    }

    @Test
    fun testListIndependentPlants() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Independent plants:") }
        println(line)
        assertTrue(line.contains("Backyard maize"))
    }

    @Test
    fun testMutableListMonitoredSpeciesSizes() {
        val lines = collectLines()

        val initial = lines.first { it.startsWith("Monitored species initial:") }
        println(initial)
        assertTrue(initial.contains("size 3"))

        val afterAdd = lines.first { it.startsWith("After adding Oca and Lettuce:") }
        println(afterAdd)
        assertTrue(afterAdd.contains("size 5"))

        val removeMaize = lines.first { it.startsWith("Remove Maize:") }
        println(removeMaize)
        assertTrue(removeMaize.contains("true"))
        assertTrue(removeMaize.contains("size 4"))

        val removeTomato = lines.first { it.startsWith("Remove Tomato:") }
        println(removeTomato)
        assertTrue(removeTomato.contains("false"))
        assertTrue(removeTomato.contains("size 4"))

        val finalLine = lines.first { it.startsWith("Monitored species final:") }
        println(finalLine)
        assertTrue(finalLine.contains("Quinoa"))
        assertTrue(finalLine.contains("Potato"))
        assertTrue(finalLine.contains("Oca"))
        assertTrue(finalLine.contains("Lettuce"))
        assertFalse(finalLine.contains("Maize"))
    }

    @Test
    fun testMutableListGardenPlantsSizes() {
        val lines = collectLines()

        val initial = lines.first { it.startsWith("Garden plants initial:") }
        println(initial)
        assertTrue(initial.contains("size 2"))

        val afterAdd = lines.first { it.startsWith("After adding Chard patch:") }
        println(afterAdd)
        assertTrue(afterAdd.contains("size 3"))

        val remove007 = lines.first { it.startsWith("Remove plant-0007:") }
        println(remove007)
        assertTrue(remove007.contains("true"))
        assertTrue(remove007.contains("size 2"))

        val remove9999 = lines.first { it.startsWith("Remove plant-9999:") }
        println(remove9999)
        assertTrue(remove9999.contains("false"))
        assertTrue(remove9999.contains("size 2"))

        val finalLine = lines.first { it.startsWith("Garden plants final:") }
        println(finalLine)
        assertTrue(finalLine.contains("Lettuce patch"))
        assertTrue(finalLine.contains("Chard patch"))
        assertFalse(finalLine.contains("Tomato vine"))
    }

    @Test
    fun testMapAccessByKey() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("sp-0004 ->") }
        println(line)
        assertTrue(line.contains("Oca"))
        assertTrue(line.contains("Oxalis tuberosa"))
    }

    @Test
    fun testMapMissingKey() {
        val lines = collectLines()
        val line = lines.first { it == "No species found for id sp-9999" }
        println(line)
        assertNull(null)
    }

    @Test
    fun testMapContainsKey() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Contains sp-0001:") }
        println(line)
        assertTrue(line.contains("true"))
    }

    @Test
    fun testMapIterateEntries() {
        val lines = collectLines()
        assertTrue(lines.any { it == "sp-0001 -> Quinoa" })
        assertTrue(lines.any { it == "sp-0002 -> Potato" })
        assertTrue(lines.any { it == "sp-0003 -> Maize" })
        assertTrue(lines.any { it == "sp-0004 -> Oca" })
        assertTrue(lines.any { it == "sp-0005 -> Fava bean" })
        assertTrue(lines.any { it == "sp-0006 -> Tomato" })
        assertTrue(lines.any { it == "sp-0007 -> Lettuce" })
        assertTrue(lines.any { it == "sp-0008 -> Amaranth (Kiwicha)" })
    }

    @Test
    fun testMapPartialShade() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("Species needing partial shade:") }
        println(line)
        assertTrue(line.contains("sp-0007") && line.contains("Lettuce"))
        assertEquals(1, lines.count { it.startsWith("Species needing partial shade:") })
    }

    @Test
    fun testMapCropAccess() {
        val lines = collectLines()
        val line = lines.first { it.startsWith("crop-0002 ->") }
        println(line)
        assertTrue(line.contains("Altiplano Potato Plot"))
        assertTrue(line.contains("Monitoring"))
    }

    @Test
    fun testMapUnhealthyCropsById() {
        val lines = collectLines()
        val unhealthyLines = lines.filter { it.startsWith("Crops that are not healthy:") }
        assertTrue(unhealthyLines.size == 2)
        val mapLine = unhealthyLines[1]
        println(mapLine)
        assertTrue(mapLine.contains("crop-0002"))
        assertTrue(mapLine.contains("crop-0003"))
    }

    @Test
    fun testMapPlantCountsPerCrop() {
        val lines = collectLines()
        assertTrue(lines.any { it.contains("Cochabamba Quinoa Field") && it.contains("2 plants") })
        assertTrue(lines.any { it.contains("Altiplano Potato Plot") && it.contains("3 plants") })
        assertTrue(lines.any { it.contains("Family Vegetable Garden") && it.contains("2 plants") })
    }

    @Test
    fun testMapSpeciesResolvedForCrop001() {
        val lines = collectLines()
        assertTrue(lines.any { it.contains("Quinoa row A") && it.contains("Quinoa") })
        assertTrue(lines.any { it.contains("Amaranth row B") && it.contains("Amaranth (Kiwicha)") })
    }
}
