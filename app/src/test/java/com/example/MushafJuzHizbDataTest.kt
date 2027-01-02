package com.example

import com.example.data.mushaf.AyahPosition
import com.example.data.mushaf.MushafJuzHizbData
import com.example.data.mushaf.MushafLine
import com.example.data.mushaf.MushafLineType
import com.example.data.mushaf.MushafPageData
import com.example.data.mushaf.MushafWordItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MushafJuzHizbDataTest {

    @Test
    fun listsHaveExactCountsAndStrictlyAscendingOrder() {
        assertEquals(30, MushafJuzHizbData.JUZ_STARTS.size)
        assertEquals(240, MushafJuzHizbData.RUB_STARTS.size)
        assertEquals(60, MushafJuzHizbData.HIZB_STARTS.size)

        for (i in 1 until MushafJuzHizbData.JUZ_STARTS.size) {
            assertTrue(
                "JUZ_STARTS[$i] must be after JUZ_STARTS[${i - 1}]",
                MushafJuzHizbData.JUZ_STARTS[i] > MushafJuzHizbData.JUZ_STARTS[i - 1]
            )
        }
        for (i in 1 until MushafJuzHizbData.RUB_STARTS.size) {
            assertTrue(
                "RUB_STARTS[$i] must be after RUB_STARTS[${i - 1}]",
                MushafJuzHizbData.RUB_STARTS[i] > MushafJuzHizbData.RUB_STARTS[i - 1]
            )
        }
        for (juz in 1..30) {
            assertEquals(
                "Odd Hizb ${juz * 2 - 1} must match Juz $juz start",
                MushafJuzHizbData.JUZ_STARTS[juz - 1],
                MushafJuzHizbData.hizbStartAyah(juz * 2 - 1)
            )
            assertEquals(
                "Quarter ${(juz - 1) * 8 + 1} must match Juz $juz start",
                MushafJuzHizbData.JUZ_STARTS[juz - 1],
                MushafJuzHizbData.RUB_STARTS[(juz - 1) * 8]
            )
        }
        assertEquals(AyahPosition(2, 75), MushafJuzHizbData.hizbStartAyah(2))
        assertEquals(AyahPosition(78, 1), MushafJuzHizbData.JUZ_STARTS[29])
    }

    @Test
    fun quarterLabelsMatchSpec() {
        assertEquals("Hizb 1", MushafJuzHizbData.hizbQuarterLabel(1))
        assertEquals("¼ Hizb 1", MushafJuzHizbData.hizbQuarterLabel(2))
        assertEquals("½ Hizb 1", MushafJuzHizbData.hizbQuarterLabel(3))
        assertEquals("¾ Hizb 1", MushafJuzHizbData.hizbQuarterLabel(4))
        assertEquals("Hizb 2", MushafJuzHizbData.hizbQuarterLabel(5))
        assertEquals("¼ Hizb 7", MushafJuzHizbData.hizbQuarterLabel(26))
        assertEquals("¾ Hizb 60", MushafJuzHizbData.hizbQuarterLabel(240))
    }

    @Test
    fun boundaryAyahLookupsAreExact() {
        assertEquals(1, MushafJuzHizbData.juzForAyah(1, 1))
        assertEquals(1, MushafJuzHizbData.quarterForAyah(1, 1))
        assertEquals("Hizb 1", MushafJuzHizbData.hizbQuarterLabel(MushafJuzHizbData.quarterForAyah(1, 1)))

        assertEquals(1, MushafJuzHizbData.hizbForAyah(2, 74))
        assertEquals(2, MushafJuzHizbData.hizbForAyah(2, 75))

        assertEquals(1, MushafJuzHizbData.juzForAyah(2, 141))
        assertEquals(2, MushafJuzHizbData.juzForAyah(2, 142))
        assertEquals(3, MushafJuzHizbData.hizbForAyah(2, 142))

        // Page 65 starts at 3:113 -> quarter 26 -> "¼ Hizb 7"
        val q65 = MushafJuzHizbData.quarterForAyah(3, 113)
        assertEquals(26, q65)
        assertEquals("¼ Hizb 7", MushafJuzHizbData.hizbQuarterLabel(q65))

        // Page 604 starts with Surah Al-Ikhlas (112:1) -> Juz 30, ¾ Hizb 60
        assertEquals(30, MushafJuzHizbData.juzForAyah(112, 1))
        assertEquals(240, MushafJuzHizbData.quarterForAyah(112, 1))
        assertEquals("¾ Hizb 60", MushafJuzHizbData.hizbQuarterLabel(MushafJuzHizbData.quarterForAyah(112, 1)))
    }

    @Test
    fun pageLookupSkipsSurahNameAndBasmallahLines() {
        val page604 = MushafPageData(
            pageNumber = 604,
            headerSurah = null,
            lines = listOf(
                MushafLine(1, MushafLineType.SURAH_NAME, true, emptyList(), 112, null),
                MushafLine(
                    2,
                    MushafLineType.BASMALLAH,
                    true,
                    listOf(MushafWordItem(1, "b", false, surah = 1, ayah = 1)),
                    null,
                    null
                ),
                MushafLine(
                    3,
                    MushafLineType.AYAH,
                    false,
                    listOf(MushafWordItem(999, "q", false, surah = 112, ayah = 1)),
                    null,
                    null
                )
            )
        )

        assertEquals(AyahPosition(112, 1), MushafJuzHizbData.firstAyahOfPage(page604))
        assertEquals(30, MushafJuzHizbData.juzForPage(page604))
        assertEquals(60, MushafJuzHizbData.hizbForPage(page604))
        assertEquals("¾ Hizb 60", MushafJuzHizbData.hizbQuarterLabelForPage(page604))
    }
}
