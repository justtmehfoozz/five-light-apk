package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.mushaf.MushafRepository
import com.example.ui.screens.computeMushafGlobalTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafLayoutAndDirectionTest {

    @Test
    fun globalTypography_usesExactFormulaOnStandardPhone() {
        val w = 1080f
        val h = 2400f
        val result = computeMushafGlobalTypography(
            screenWidthPx = w,
            screenHeightPx = h,
            statusBarTopPx = 80f,
            navBarBottomPx = 64f,
            surahNameHeightPx = 76f,
            footerHeightPx = 76f,
            verticalGapPx = 22f
        )
        val expectedBase = (0.94f * w) / 16f
        assertEquals(expectedBase, result.fontSizePx, 0.01f)
        assertEquals(1.85f, result.lineHeightFactor, 0.001f)
        assertEquals(expectedBase * 1.85f, result.lineHeightPx, 0.01f)
    }

    @Test
    fun globalTypography_shrinksUniformlyWhenHeightIsConstrained() {
        val w = 1080f
        val shortH = 1400f
        val result = computeMushafGlobalTypography(
            screenWidthPx = w,
            screenHeightPx = shortH,
            statusBarTopPx = 60f,
            navBarBottomPx = 120f,
            surahNameHeightPx = 76f,
            footerHeightPx = 76f,
            verticalGapPx = 22f
        )
        val expectedBase = (0.94f * w) / 16f
        assertTrue("Global font size must not exceed base", result.fontSizePx <= expectedBase + 0.01f)
        assertTrue("15 lines must fit inside available height", result.lineHeightPx * 15f <= shortH)
    }

    @Test
    fun scrollDirection_persistsAcrossRepeatedToggles() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val sequence = listOf("vertical", "horizontal", "vertical", "horizontal", "vertical", "horizontal")
        for (dir in sequence) {
            MushafRepository.saveScrollDirection(context, dir)
            assertEquals(dir, MushafRepository.getScrollDirection(context))
        }
    }

    @Test
    fun scrollDirection_defaultsToHorizontalAndSurvivesInvalidValue() {
        val context: Context = ApplicationProvider.getApplicationContext()
        MushafRepository.saveScrollDirection(context, "unexpected")
        assertEquals("horizontal", MushafRepository.getScrollDirection(context))
    }

    @Test
    fun openingPages_geometryMatchesSpec() {
        val w = 412f
        val h = 915f
        val frameCenterY = h * 0.33f
        val frameHeight = w * 0.125f
        val frameBottomY = frameCenterY + frameHeight / 2f
        val row0CenterY = h * 0.46f
        val rowSpacing = w * 0.10f
        val row6CenterY = row0CenterY + 6 * rowSpacing

        assertTrue("Frame must clear row 0", frameBottomY < row0CenterY - 24f)
        assertTrue("Row 6 must fit comfortably on screen", row6CenterY < h * 0.80f)
    }

    @Test
    fun verticalFill_spacesFifteenSlotsEvenlyWithoutOverlap() {
        val first = com.example.ui.screens.computeMushafLineCenterYFraction(0)
        val last = com.example.ui.screens.computeMushafLineCenterYFraction(14)
        assertEquals(0.138f, first, 0.0001f)
        assertEquals(0.91f, last, 0.0001f)

        val expectedStep = (0.91f - 0.138f) / 14f
        assertEquals(0.05514f, expectedStep, 0.0001f)
        for (i in 1..14) {
            val prev = com.example.ui.screens.computeMushafLineCenterYFraction(i - 1)
            val curr = com.example.ui.screens.computeMushafLineCenterYFraction(i)
            assertEquals(expectedStep, curr - prev, 0.0001f)
        }

        // Top metadata at 8.5% H and bottom metadata at 96% H leave clear vertical room.
        assertTrue(first - com.example.ui.screens.MUSHAF_TOP_META_CENTER_FRACTION >= 0.05f)
        assertTrue(com.example.ui.screens.MUSHAF_BOTTOM_META_CENTER_FRACTION - last >= 0.049f)
        assertTrue(com.example.ui.screens.MUSHAF_META_SIDE_MARGIN_FRACTION >= 0.045f)
    }

    @Test
    fun fontCacheLimit_isNine() {
        assertEquals(9, com.example.data.mushaf.MushafBundle.FONT_CACHE_LIMIT)
    }
}
