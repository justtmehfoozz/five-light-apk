package com.example

import com.example.data.db.PrayerLogEntity
import com.example.data.model.AdhkarSession
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.util.FiveLightContextEngine
import com.example.data.util.PrayerCalc
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LightPathTimingTest {

    private lateinit var originalTz: TimeZone
    private val utc = TimeZone.getTimeZone("UTC")

    @Before
    fun setUp() {
        originalTz = PrayerCalc.activeTimeZone
        PrayerCalc.activeTimeZone = utc
    }

    @After
    fun tearDown() {
        PrayerCalc.activeTimeZone = originalTz
    }

    private fun atUtc(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sampleDayPrayers(): List<PrayerItem> {
        val fajr = atUtc(2026, Calendar.DECEMBER, 24, 5, 0)
        val sunrise = atUtc(2026, Calendar.DECEMBER, 24, 6, 30)
        val dhuhr = atUtc(2026, Calendar.DECEMBER, 24, 12, 15)
        val asr = atUtc(2026, Calendar.DECEMBER, 24, 15, 0)
        val maghrib = atUtc(2026, Calendar.DECEMBER, 24, 17, 0)
        val isha = atUtc(2026, Calendar.DECEMBER, 24, 20, 0)
        return listOf(
            PrayerItem(PrayerName.FAJR, "05:00", fajr, false, false),
            PrayerItem(PrayerName.SUNRISE, "06:30", sunrise, false, false),
            PrayerItem(PrayerName.DHUHR, "12:15", dhuhr, false, false),
            PrayerItem(PrayerName.ASR, "15:00", asr, false, false),
            PrayerItem(PrayerName.MAGHRIB, "17:00", maghrib, false, false),
            PrayerItem(PrayerName.ISHA, "20:00", isha, false, false)
        )
    }

    @Test
    fun tahajjudLastThird_usesMaghribToNextFajr_evening() {
        val prayers = sampleDayPrayers()
        val now = atUtc(2026, Calendar.DECEMBER, 24, 21, 0)
        val window = PrayerCalc.calculateTahajjudWindow(prayers, is24Hour = true, nowMillis = now)
        assertNotNull(window)
        window!!
        // Maghrib 17:00 -> next Fajr 05:00 = 12 hours. One third = 4 hours.
        // Last third starts at 05:00 - 4h = 01:00 (NOT 02:00 from Isha 20:00 -> 05:00!).
        val expectedStart = atUtc(2026, Calendar.DECEMBER, 25, 1, 0)
        val expectedEnd = atUtc(2026, Calendar.DECEMBER, 25, 5, 0)
        assertEquals(expectedStart, window.startMillis)
        assertEquals(expectedEnd, window.endMillis)
        assertEquals("01:00", window.startFormatted)
        assertEquals("05:00", window.endFormatted)
        // Halfway between 17:00 and next 05:00 = 17:00 + 6h = 23:00
        assertEquals(atUtc(2026, Calendar.DECEMBER, 24, 23, 0), window.islamicMidnightMillis)
        assertEquals("23:00", window.islamicMidnightFormatted)
        assertFalse(window.isCurrent)
    }

    @Test
    fun tahajjudLastThird_usesMaghribToNextFajr_midnightToFajr() {
        val prayers = sampleDayPrayers()
        val now = atUtc(2026, Calendar.DECEMBER, 24, 2, 0)
        val window = PrayerCalc.calculateTahajjudWindow(prayers, is24Hour = true, nowMillis = now)
        assertNotNull(window)
        window!!
        // Yesterday Maghrib 17:00 -> Today Fajr 05:00 = 12h. Last third = 01:00..05:00.
        assertEquals(atUtc(2026, Calendar.DECEMBER, 24, 1, 0), window.startMillis)
        assertEquals(atUtc(2026, Calendar.DECEMBER, 24, 5, 0), window.endMillis)
        // Halfway between yesterday 17:00 and today 05:00 = yesterday 23:00.
        assertEquals(atUtc(2026, Calendar.DECEMBER, 23, 23, 0), window.islamicMidnightMillis)
        assertEquals("23:00", window.islamicMidnightFormatted)
        assertTrue(window.isCurrent)
    }

    @Test
    fun eveningAdhkar_startsAtAsr_andSitsBetweenAsrAndMaghrib() {
        val prayers = sampleDayPrayers()
        val now = atUtc(2026, Calendar.DECEMBER, 24, 16, 0) // Between Asr (15:00) and Maghrib (17:00)
        val nodes = FiveLightContextEngine.computePrayerJourney(
            fardPrayers = prayers,
            naflPrayers = emptyList(),
            todayPrayerLog = null,
            is24Hour = true,
            nowMillis = now,
            todayDateString = "2026-12-24",
            yesterdayDateString = "2026-12-23"
        )
        val asrIdx = nodes.indexOfFirst { it.id == "asr" }
        val eveningIdx = nodes.indexOfFirst { it.id == "evening_adhkar" }
        val maghribIdx = nodes.indexOfFirst { it.id == "maghrib" }

        assertTrue(asrIdx >= 0 && eveningIdx == asrIdx + 1 && maghribIdx == eveningIdx + 1)

        val asrNode = nodes[asrIdx]
        val eveningNode = nodes[eveningIdx]
        assertEquals(asrNode.timeMillis, eveningNode.timeMillis)
        assertEquals(AdhkarSession.EVENING, eveningNode.adhkarSession)
        assertTrue(asrNode.isCurrentNow)
        assertFalse(eveningNode.isCurrentNow)
        assertTrue(eveningNode.isActiveWindow)
        assertFalse(eveningNode.isPassed)
    }

    @Test
    fun midnightToFajr_belongsToPreviousNight_andUsesPreviousNightLog() {
        val prayers = sampleDayPrayers()
        val prevLog = PrayerLogEntity(
            date = "2026-12-23",
            maghribCompleted = true,
            ishaMissed = true
        )
        val todayLog = PrayerLogEntity(
            date = "2026-12-24",
            fajrCompleted = false
        )

        // 00:30 is after Isha (20:00 prev night) and before Tahajjud (01:00)
        val beforeTahajjud = atUtc(2026, Calendar.DECEMBER, 24, 0, 30)
        val nodesBefore = FiveLightContextEngine.computePrayerJourney(
            fardPrayers = prayers,
            naflPrayers = emptyList(),
            todayPrayerLog = todayLog,
            is24Hour = true,
            nowMillis = beforeTahajjud,
            previousNightLog = prevLog,
            todayDateString = "2026-12-24",
            yesterdayDateString = "2026-12-23"
        )
        assertEquals("maghrib", nodesBefore[0].id)
        assertEquals("isha", nodesBefore[1].id)
        assertEquals("tahajjud", nodesBefore[2].id)
        assertEquals("fajr", nodesBefore[3].id)

        assertEquals("2026-12-23", nodesBefore[0].dateString)
        assertEquals("2026-12-23", nodesBefore[1].dateString)
        assertTrue(nodesBefore[0].isCompleted)
        assertTrue(nodesBefore[1].isMissed)
        assertTrue(nodesBefore[1].isCurrentNow)
        assertTrue(nodesBefore[3].isUpcoming)

        // 02:30 is during Tahajjud (01:00..05:00)
        val duringTahajjud = atUtc(2026, Calendar.DECEMBER, 24, 2, 30)
        val nodesDuring = FiveLightContextEngine.computePrayerJourney(
            fardPrayers = prayers,
            naflPrayers = emptyList(),
            todayPrayerLog = todayLog,
            is24Hour = true,
            nowMillis = duringTahajjud,
            previousNightLog = prevLog,
            todayDateString = "2026-12-24",
            yesterdayDateString = "2026-12-23"
        )
        assertTrue(nodesDuring.first { it.id == "tahajjud" }.isCurrentNow)
        assertTrue(nodesDuring.first { it.id == "isha" }.isPassed)
    }

    @Test
    fun friday_replacesDhuhrWithJumma_andUsesVerbatimVirtuesAndNoObligatory() {
        val prayers = sampleDayPrayers()
        val now = atUtc(2026, Calendar.DECEMBER, 25, 10, 0)
        val nodes = FiveLightContextEngine.computePrayerJourney(
            fardPrayers = prayers,
            naflPrayers = emptyList(),
            todayPrayerLog = null,
            is24Hour = true,
            nowMillis = now,
            todayDateString = "2026-12-25",
            yesterdayDateString = "2026-12-24",
            isFriday = true
        )

        val dhuhr = nodes.first { it.id == "dhuhr" }
        assertEquals("Jumu'ah", dhuhr.title)
        assertEquals("الجمعة", dhuhr.arabicTitle)

        val byId = nodes.associateBy { it.id }
        assertEquals("Whoever prays it is under Allah's protection. (Muslim 657)", byId["fajr"]?.virtue)
        assertEquals(
            "Whoever makes wudu well, comes to Jumu'ah, listens and stays silent is forgiven what is between it and the next Friday, plus three days. (Muslim 857)",
            byId["dhuhr"]?.virtue
        )
        assertEquals("Whoever prays the two cool prayers (Fajr and Asr) will enter Paradise. (Bukhari 574)", byId["asr"]?.virtue)
        assertEquals("The five daily prayers expiate what is between them, if major sins are avoided. (Muslim 233)", byId["maghrib"]?.virtue)
        assertEquals("Praying it in congregation is like standing half the night. (Muslim 656)", byId["isha"]?.virtue)
        assertEquals("Two rak'ahs suffice for the charity due on every joint. (Muslim 720)", byId["duha"]?.virtue)
        assertEquals("After Fajr in congregation, dhikr until sunrise, then two rak'ahs: reward like Hajj and Umrah. (Tirmidhi 586, grading differs)", byId["ishraq"]?.virtue)
        assertEquals("In the last third of the night Allah answers those who call on Him. (Bukhari 1145)", byId["tahajjud"]?.virtue)
        assertEquals("One who remembers his Lord is like the living compared to the dead. (Bukhari 6407)", byId["morning_adhkar"]?.virtue)
        assertEquals("One who remembers his Lord is like the living compared to the dead. (Bukhari 6407)", byId["evening_adhkar"]?.virtue)

        val weekdayNodes = FiveLightContextEngine.computePrayerJourney(
            fardPrayers = prayers,
            naflPrayers = emptyList(),
            todayPrayerLog = null,
            is24Hour = true,
            nowMillis = now,
            todayDateString = "2026-12-24",
            yesterdayDateString = "2026-12-23",
            isFriday = false
        )
        val weekdayDhuhr = weekdayNodes.first { it.id == "dhuhr" }
        assertEquals("Dhuhr", weekdayDhuhr.title)
        assertEquals("The five prayers are like a river that washes away sins. (Bukhari 528)", weekdayDhuhr.virtue)

        nodes.forEach { node ->
            assertFalse("Unexpected Obligatory text in ${node.id}", node.subtitle.contains("Obligatory", ignoreCase = true))
        }
    }
}
