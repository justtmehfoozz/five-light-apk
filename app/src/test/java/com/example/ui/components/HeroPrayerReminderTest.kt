package com.example.ui.components

import com.example.data.db.PrayerLogEntity
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.model.QuranTranslation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HeroPrayerReminderTest {

    private fun timeAt(hour: Int, minute: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 27, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sampleDayPrayers(): List<PrayerItem> = listOf(
        PrayerItem(PrayerName.FAJR, "5:30 AM", timeAt(5, 30)),
        PrayerItem(PrayerName.SUNRISE, "7:00 AM", timeAt(7, 0)),
        PrayerItem(PrayerName.DHUHR, "12:30 PM", timeAt(12, 30)),
        PrayerItem(PrayerName.ASR, "3:45 PM", timeAt(15, 45)),
        PrayerItem(PrayerName.MAGHRIB, "6:00 PM", timeAt(18, 0)),
        PrayerItem(PrayerName.ISHA, "7:30 PM", timeAt(19, 30))
    )

    @Test
    fun fajrNearSunrise_showsReminderUntilSunrise_notDhuhr() {
        val prayers = sampleDayPrayers()
        val unprayedLog = PrayerLogEntity(date = "2026-12-27")

        // 5:50 AM -> 70 min before sunrise (not in last hour yet)
        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(5, 50)))

        // 6:20 AM -> 40 min before sunrise -> MUST show Fajr reminder
        val result = evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(6, 20))
        assertNotNull(result)
        assertEquals(PrayerName.FAJR, result!!.prayerName)
        assertEquals("Fajr", result.displayName)
        assertEquals(40 * 60 * 1000L, result.remainingMillis)
        assertEquals(timeAt(7, 0), result.windowEndMillis)

        // When marked prayed -> MUST hide
        val prayedLog = unprayedLog.copy(fajrCompleted = true)
        assertNull(evaluateCurrentPrayerReminder(prayers, prayedLog, isFriday = false, nowMillis = timeAt(6, 20)))
    }

    @Test
    fun betweenSunriseAndDhuhr_neverShowsReminder() {
        val prayers = sampleDayPrayers()
        val unprayedLog = PrayerLogEntity(date = "2026-12-27")

        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(7, 15)))
        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(11, 50)))
        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(12, 29)))
    }

    @Test
    fun dhuhrInLastHour_showsReminderAndHidesWhenPrayed() {
        val prayers = sampleDayPrayers()
        val unprayedLog = PrayerLogEntity(date = "2026-12-27")

        // 2:44 PM -> 61 min before Asr (3:45 PM) -> hidden
        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(14, 44)))

        // 3:00 PM -> 45 min before Asr -> MUST show Dhuhr reminder
        val result = evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(15, 0))
        assertNotNull(result)
        assertEquals(PrayerName.DHUHR, result!!.prayerName)
        assertEquals("Dhuhr", result.displayName)
        assertEquals(45 * 60 * 1000L, result.remainingMillis)

        // On Friday -> display name is Jumu'ah
        val fridayResult = evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = true, nowMillis = timeAt(15, 0))
        assertEquals("Jumu'ah", fridayResult!!.displayName)

        // When marked prayed -> hidden
        val prayedLog = unprayedLog.copy(dhuhrCompleted = true)
        assertNull(evaluateCurrentPrayerReminder(prayers, prayedLog, isFriday = false, nowMillis = timeAt(15, 0)))
    }

    @Test
    fun ishaAcrossMidnight_showsReminderInLastHourBeforeFajr() {
        val prayers = sampleDayPrayers()
        val unprayedLog = PrayerLogEntity(date = "2026-12-27")

        // 11:30 PM -> 6h before next Fajr (5:30 AM) -> hidden
        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(23, 30)))

        // 2:00 AM -> 3h30m before Fajr -> hidden
        assertNull(evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(2, 0)))

        // 4:45 AM -> 45 min before Fajr (5:30 AM) -> MUST show Isha reminder
        val result = evaluateCurrentPrayerReminder(prayers, unprayedLog, isFriday = false, nowMillis = timeAt(4, 45))
        assertNotNull(result)
        assertEquals(PrayerName.ISHA, result!!.prayerName)
        assertEquals("Isha", result.displayName)
        assertEquals(45 * 60 * 1000L, result.remainingMillis)
        assertEquals(timeAt(5, 30), result.windowEndMillis)

        // When marked prayed -> hidden
        val prayedLog = unprayedLog.copy(ishaCompleted = true)
        assertNull(evaluateCurrentPrayerReminder(prayers, prayedLog, isFriday = false, nowMillis = timeAt(4, 45)))
    }

    @Test
    fun localizedReminderCopy_matchesEnglishAndRomanUrdu() {
        assertEquals(
            "Fajr time is ending. Prayed it? Tap to mark",
            formatPrayerReminderPrompt("Fajr", QuranTranslation.ENGLISH)
        )
        assertEquals(
            "Fajr marked",
            formatPrayerReminderConfirmation("Fajr", QuranTranslation.ENGLISH)
        )
        assertEquals(
            "Fajr ka waqt khatam hone wala hai. Padh li? Tap karke mark karein",
            formatPrayerReminderPrompt("Fajr", QuranTranslation.ROMAN_URDU)
        )
        assertEquals(
            "Fajr ki namaz mark ho gayi",
            formatPrayerReminderConfirmation("Fajr", QuranTranslation.ROMAN_URDU)
        )
    }
}
