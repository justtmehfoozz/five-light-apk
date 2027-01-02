package com.example

import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.computeMushafLineHorizontalPlacements
import com.example.ui.screens.crossedMushafMultipleOfTen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MushafSmoothnessTest {

    @Test
    fun crossedMultipleOfTen_handlesForwardBackwardAndMultiStep() {
        // Reaching 10 going forward
        assertTrue(crossedMushafMultipleOfTen(9, 10))
        // Leaving 10 going forward
        assertFalse(crossedMushafMultipleOfTen(10, 11))
        // Crossing multiple 10s going forward
        assertTrue(crossedMushafMultipleOfTen(8, 25))
        // Staying within same decade
        assertFalse(crossedMushafMultipleOfTen(11, 19))
        // Reaching 10 going backward
        assertTrue(crossedMushafMultipleOfTen(11, 10))
        // Leaving 10 going backward
        assertFalse(crossedMushafMultipleOfTen(10, 9))
        // Crossing 20 going backward
        assertTrue(crossedMushafMultipleOfTen(22, 18))
        // Same page
        assertFalse(crossedMushafMultipleOfTen(10, 10))
        assertFalse(crossedMushafMultipleOfTen(600, 600))
        // Reaching 600
        assertTrue(crossedMushafMultipleOfTen(599, 600))
        assertTrue(crossedMushafMultipleOfTen(601, 600))
    }

    @Test
    fun horizontalPlacement_justifiedSpreadsRtlAcrossTargetWidth() {
        val widths = floatArrayOf(100f, 120f, 80f)
        val target = 500f
        val p = computeMushafLineHorizontalPlacements(widths, target, centeredWordGapPx = 10f, forceCentered = false)
        assertEquals(1f, p.fitScaleX, 0.0001f)
        assertEquals(target, p.layoutWidth, 0.0001f)
        // Word 0 ends at right edge (500)
        assertEquals(500f, p.wordLefts[0] + widths[0], 0.001f)
        // Last word starts at left edge (0)
        assertEquals(0f, p.wordLefts[2], 0.001f)
        // Equal gap = (500 - 300) / 2 = 100
        val gap01 = p.wordLefts[0] - (p.wordLefts[1] + widths[1])
        val gap12 = p.wordLefts[1] - (p.wordLefts[2] + widths[2])
        assertEquals(100f, gap01, 0.001f)
        assertEquals(100f, gap12, 0.001f)
    }

    @Test
    fun horizontalPlacement_centeredUsesGapAndCentersBlock() {
        val widths = floatArrayOf(100f, 100f)
        val target = 500f
        val gap = 20f
        val p = computeMushafLineHorizontalPlacements(widths, target, centeredWordGapPx = gap, forceCentered = true)
        assertEquals(1f, p.fitScaleX, 0.0001f)
        // Used width = 220 -> centered in 500 -> [140..360]
        assertEquals(360f, p.wordLefts[0] + widths[0], 0.001f)
        assertEquals(260f, p.wordLefts[0], 0.001f)
        assertEquals(240f, p.wordLefts[1] + widths[1], 0.001f)
        assertEquals(140f, p.wordLefts[1], 0.001f)
    }

    @Test
    fun horizontalPlacement_overflowCompressesWithZeroGap() {
        val widths = floatArrayOf(300f, 300f)
        val target = 500f
        val p = computeMushafLineHorizontalPlacements(widths, target, centeredWordGapPx = 15f, forceCentered = false)
        assertEquals(500f / 600f, p.fitScaleX, 0.0001f)
        assertEquals(600f, p.layoutWidth, 0.001f)
        assertEquals(300f, p.wordLefts[0], 0.001f)
        assertEquals(0f, p.wordLefts[1], 0.001f)
    }

    @Test
    fun layoutCacheLimit_isTwelve() {
        assertEquals(12, MushafBundle.LAYOUT_CACHE_LIMIT)
    }
}
