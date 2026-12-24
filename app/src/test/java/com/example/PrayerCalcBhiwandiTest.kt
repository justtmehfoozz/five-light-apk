package com.example

import com.example.data.model.CalcMethod
import com.example.data.model.Madhab
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.util.PrayerCalc
import com.example.data.util.ZawalCalc
import com.example.data.util.ZawalDisplayMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.SimpleTimeZone
import kotlin.math.abs

class PrayerCalcBhiwandiTest {

    private val bhiwandiLat = 19.2812
    private val bhiwandiLon = 73.0483
    private val istOffsetHours = 5.5
    private val istTz = SimpleTimeZone((istOffsetHours * 3600000).toInt(), "GMT+05:30")

    private fun dateInIst(year: Int, month: Int, day: Int) = Calendar.getInstance(istTz).apply {
        set(year, month - 1, day, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    private fun minutesOfDay(item: PrayerItem): Int {
        val cal = Calendar.getInstance(istTz).apply { timeInMillis = item.timeMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun assertMatchesReferenceWithinOneMinute(
        year: Int,
        month: Int,
        day: Int,
        refSunriseHour: Int,
        refSunriseMin: Int,
        refSunsetHour: Int,
        refSunsetMin: Int,
        expectedDhuhrFormatted: String
    ) {
        val times = PrayerCalc.calculatePrayerTimes(
            latitude = bhiwandiLat,
            longitude = bhiwandiLon,
            date = dateInIst(year, month, day),
            method = CalcMethod.KARACHI,
            madhab = Madhab.STANDARD,
            timeZoneOffsetHours = istOffsetHours,
            is24Hour = false
        )
        val byName = times.associateBy { it.name }
        val sunrise = byName.getValue(PrayerName.SUNRISE)
        val maghrib = byName.getValue(PrayerName.MAGHRIB)
        val dhuhr = byName.getValue(PrayerName.DHUHR)

        val refSunriseMins = refSunriseHour * 60 + refSunriseMin
        val refSunsetMins = refSunsetHour * 60 + refSunsetMin
        val actualSunriseMins = minutesOfDay(sunrise)
        val actualMaghribMins = minutesOfDay(maghrib)

        assertTrue(
            "Sunrise on $year-$month-$day expected within 1m of $refSunriseHour:${"%02d".format(refSunriseMin)}, got ${sunrise.timeFormatted}",
            abs(actualSunriseMins - refSunriseMins) <= 1
        )
        assertTrue(
            "Sunset/Maghrib on $year-$month-$day expected within 1m of $refSunsetHour:${"%02d".format(refSunsetMin)}, got ${maghrib.timeFormatted}",
            abs(actualMaghribMins - refSunsetMins) <= 1
        )
        assertTrue(
            "Maghrib must never be earlier than sunset reference on $year-$month-$day: got ${maghrib.timeFormatted}",
            actualMaghribMins >= refSunsetMins
        )
        assertEquals(expectedDhuhrFormatted, dhuhr.timeFormatted)

        // Display string and epoch millis (alarms/countdown/Hijri) must match exactly to the minute with 0 seconds
        times.forEach { item ->
            val cal = Calendar.getInstance(istTz).apply { timeInMillis = item.timeMillis }
            assertEquals("Seconds should be 0 for ${item.name}", 0, cal.get(Calendar.SECOND))
            assertEquals("Millis should be 0 for ${item.name}", 0, cal.get(Calendar.MILLISECOND))
            assertEquals(
                "Formatted time and epoch millis must match for ${item.name}",
                PrayerCalc.formatTime(item.timeMillis, false, istTz),
                item.timeFormatted
            )
        }
    }

    @Test
    fun bhiwandi_dec24_2026_matchesNoaaReference() {
        // NOAA Solar Calculator ref for Bhiwandi (19.2812N, 73.0483E, IST): SR 07:08:08, Noon 12:37:16, SS 18:06:26
        assertMatchesReferenceWithinOneMinute(
            year = 2026, month = 12, day = 24,
            refSunriseHour = 7, refSunriseMin = 8,
            refSunsetHour = 18, refSunsetMin = 6,
            expectedDhuhrFormatted = "12:40 PM"
        )
    }

    @Test
    fun bhiwandi_mar21_2026_matchesNoaaReference() {
        // NOAA Solar Calculator ref for Bhiwandi (19.2812N, 73.0483E, IST): SR 06:41:18, Noon 12:45:00, SS 18:48:59
        assertMatchesReferenceWithinOneMinute(
            year = 2026, month = 3, day = 21,
            refSunriseHour = 6, refSunriseMin = 41,
            refSunsetHour = 18, refSunsetMin = 49,
            expectedDhuhrFormatted = "12:48 PM"
        )
    }

    @Test
    fun bhiwandi_jun21_2026_matchesNoaaReference() {
        // NOAA Solar Calculator ref for Bhiwandi (19.2812N, 73.0483E, IST): SR 06:00:44, Noon 12:39:35, SS 19:18:26
        assertMatchesReferenceWithinOneMinute(
            year = 2026, month = 6, day = 21,
            refSunriseHour = 6, refSunriseMin = 1,
            refSunsetHour = 19, refSunsetMin = 18,
            expectedDhuhrFormatted = "12:42 PM"
        )
    }

    @Test
    fun zawalEndsAtUpdatedDhuhrTime_dec24_2026() {
        val times = PrayerCalc.calculatePrayerTimes(
            latitude = bhiwandiLat,
            longitude = bhiwandiLon,
            date = dateInIst(2026, 12, 24),
            method = CalcMethod.KARACHI,
            madhab = Madhab.STANDARD,
            timeZoneOffsetHours = istOffsetHours,
            is24Hour = false
        )
        val dhuhr = times.first { it.name == PrayerName.DHUHR }
        val activeInfo = ZawalCalc.calculateZawalInfo(times, false, dhuhr.timeMillis - 60_000L)
        val afterInfo = ZawalCalc.calculateZawalInfo(times, false, dhuhr.timeMillis)

        assertEquals(ZawalDisplayMode.ACTIVE, activeInfo.mode)
        assertEquals(dhuhr.timeMillis, activeInfo.zawalEndMillis)
        assertEquals(ZawalDisplayMode.HIDDEN, afterInfo.mode)
    }
}
