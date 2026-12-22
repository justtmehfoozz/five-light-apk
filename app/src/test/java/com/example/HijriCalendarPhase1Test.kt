package com.example

import com.example.data.model.CalcMethod
import com.example.data.model.CityLocation
import com.example.data.model.HijriDateMethod
import com.example.data.repository.IslamicDateRepository
import com.example.data.util.HijriCalc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import java.util.TimeZone

/**
 * Pure JVM unit tests (no Android runtime dependency) for Phase 1 Hijri Calendar upgrade.
 */
class HijriCalendarPhase1Test {

    private val method = HijriDateMethod.REGIONAL_INDIA

    private fun parseTimestamp(dateTime: String, timeZone: TimeZone): Long {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            this.timeZone = timeZone
        }
        return sdf.parse(dateTime)!!.time
    }

    @Test
    fun dec22_2026_daytime_is_12_rajab_1448_under_tuesday() {
        val dec22 = LocalDate.of(2026, 12, 22)
        assertEquals(DayOfWeek.TUESDAY, dec22.dayOfWeek)

        val (hDay, hMonth, hYear) = HijriCalc.gregorianToHijri(dec22, method, adjustmentDays = 0)
        assertEquals(12, hDay)
        assertEquals(7, hMonth)
        assertEquals(1448, hYear)

        val pairedG = HijriCalc.hijriToGregorian(1448, 7, 12, method, adjustmentDays = 0)
        assertEquals(dec22, pairedG)

        val startCol = HijriCalc.getStartWeekday(1448, 7, method, adjustmentDays = 0)
        val colFor12 = (startCol + 12 - 1) % 7
        // Sun=0, Mon=1, Tue=2
        assertEquals(2, colFor12)
    }

    @Test
    fun first_rajab_1448_is_dec11_2026_friday() {
        val dec11 = LocalDate.of(2026, 12, 11)
        assertEquals(DayOfWeek.FRIDAY, dec11.dayOfWeek)

        val pairedG = HijriCalc.hijriToGregorian(1448, 7, 1, method, adjustmentDays = 0)
        assertEquals(dec11, pairedG)

        val (hDay, hMonth, hYear) = HijriCalc.gregorianToHijri(dec11, method, adjustmentDays = 0)
        assertEquals(1, hDay)
        assertEquals(7, hMonth)
        assertEquals(1448, hYear)

        // Sun=0 .. Fri=5
        assertEquals(5, HijriCalc.getStartWeekday(1448, 7, method, adjustmentDays = 0))
    }

    @Test
    fun hijri_flips_at_maghrib_and_gregorian_flips_at_midnight_1min_boundaries() {
        HijriCalc.clearCacheForTesting(null)
        val repo = IslamicDateRepository()
        val mumbai = CityLocation("Mumbai", "India", 19.0760, 72.8777, 5.5, CalcMethod.KARACHI)
        repo.updateLocation(mumbai)
        repo.updateCalcMethod(CalcMethod.KARACHI)
        repo.updateHijriMethod(method)
        repo.updateCustomOffset(0)
        val tz = repo.getTimeZone()

        val dec22 = LocalDate.of(2026, 12, 22)
        val maghribMillis = repo.getMaghribMillisForDate(dec22)!!
        val oneMin = 60_000L

        // 1 minute before Maghrib on 22 Dec 2026
        val beforeMaghrib = repo.computeState(maghribMillis - oneMin)
        assertEquals(LocalDate.of(2026, 12, 22), beforeMaghrib.gregorianToday)
        assertEquals(12, beforeMaghrib.hijriToday.day)
        assertEquals(7, beforeMaghrib.hijriToday.monthNumber)
        assertFalse(beforeMaghrib.isAfterMaghrib)

        // 1 minute after Maghrib on 22 Dec 2026
        val afterMaghrib = repo.computeState(maghribMillis + oneMin)
        assertEquals(LocalDate.of(2026, 12, 22), afterMaghrib.gregorianToday)
        assertEquals(13, afterMaghrib.hijriToday.day)
        assertEquals(7, afterMaghrib.hijriToday.monthNumber)
        assertTrue(afterMaghrib.isAfterMaghrib)

        // 1 minute before midnight (22 Dec 23:59:00)
        val beforeMidnight = repo.computeState(parseTimestamp("2026-12-22 23:59:00", tz))
        assertEquals(LocalDate.of(2026, 12, 22), beforeMidnight.gregorianToday)
        assertEquals(13, beforeMidnight.hijriToday.day)
        assertTrue(beforeMidnight.isAfterMaghrib)

        // 1 minute after midnight (23 Dec 00:01:00)
        val afterMidnight = repo.computeState(parseTimestamp("2026-12-23 00:01:00", tz))
        assertEquals(LocalDate.of(2026, 12, 23), afterMidnight.gregorianToday)
        assertEquals(13, afterMidnight.hijriToday.day)
        assertFalse(afterMidnight.isAfterMaghrib)
    }

    @Test
    fun adjustment_minus1_zero_plus1_shifts_consistently() {
        val dec22 = LocalDate.of(2026, 12, 22)

        assertEquals(Triple(11, 7, 1448), HijriCalc.gregorianToHijri(dec22, method, adjustmentDays = -1))
        assertEquals(Triple(12, 7, 1448), HijriCalc.gregorianToHijri(dec22, method, adjustmentDays = 0))
        assertEquals(Triple(13, 7, 1448), HijriCalc.gregorianToHijri(dec22, method, adjustmentDays = 1))

        // Inverse mapping agrees with weekday column shift
        assertEquals(LocalDate.of(2026, 12, 23), HijriCalc.hijriToGregorian(1448, 7, 12, method, adjustmentDays = -1))
        assertEquals(LocalDate.of(2026, 12, 22), HijriCalc.hijriToGregorian(1448, 7, 12, method, adjustmentDays = 0))
        assertEquals(LocalDate.of(2026, 12, 21), HijriCalc.hijriToGregorian(1448, 7, 12, method, adjustmentDays = 1))

        assertEquals(6, HijriCalc.getStartWeekday(1448, 7, method, adjustmentDays = -1)) // Sat 12 Dec
        assertEquals(5, HijriCalc.getStartWeekday(1448, 7, method, adjustmentDays = 0))  // Fri 11 Dec
        assertEquals(4, HijriCalc.getStartWeekday(1448, 7, method, adjustmentDays = 1))  // Thu 10 Dec

        assertEquals("Adjusted \u22121 day", HijriCalc.formatAdjustmentLabel(-1))
        assertNull(HijriCalc.formatAdjustmentLabel(0))
        assertEquals("Adjusted +1 day", HijriCalc.formatAdjustmentLabel(1))
    }

    @Test
    fun adjustment_applies_even_when_cache_record_exists() {
        HijriCalc.clearCacheForTesting(null)
        HijriCalc.saveCacheRecord(
            null,
            HijriCalc.HijriCacheRecord(
                gregorianDate = "2026-12-22",
                day = 12,
                monthNumber = 7,
                monthName = "Rajab",
                monthArabic = "رجب",
                year = 1448,
                method = method.name,
                syncTimestampMillis = 1L,
                cityName = "Mumbai, India",
                latitude = 19.0760,
                longitude = 72.8777
            )
        )
        val tz = TimeZone.getTimeZone("GMT+05:30")
        val noonDec22 = parseTimestamp("2026-12-22 12:00:00", tz)

        assertEquals(11, HijriCalc.getHijriDate(noonDec22, tz, method = method, customOffsetDays = -1).day)
        assertEquals(12, HijriCalc.getHijriDate(noonDec22, tz, method = method, customOffsetDays = 0).day)
        assertEquals(13, HijriCalc.getHijriDate(noonDec22, tz, method = method, customOffsetDays = 1).day)

        HijriCalc.clearCacheForTesting(null)
    }

    @Test
    fun month_lengths_29_and_30_have_no_gaps_or_duplicates() {
        val monthLengths = (1..12).associateWith { m ->
            HijriCalc.getDaysInMonth(1448, m, method, adjustmentDays = 0)
        }
        val month29 = monthLengths.entries.first { it.value == 29 }.key
        val month30 = monthLengths.entries.first { it.value == 30 }.key

        for (adj in listOf(-1, 0, 1)) {
            for ((m, expectedLen) in listOf(month29 to 29, month30 to 30)) {
                assertEquals(expectedLen, HijriCalc.getDaysInMonth(1448, m, method, adj))
                val dates = (1..expectedLen).map { d ->
                    HijriCalc.hijriToGregorian(1448, m, d, method, adj)
                }
                // Strictly consecutive, unique dates
                assertEquals(expectedLen, dates.toSet().size)
                for (i in 1 until dates.size) {
                    assertEquals(dates[i - 1].plusDays(1), dates[i])
                }
                // Round-trip matches every day
                dates.forEachIndexed { idx, g ->
                    assertEquals(Triple(idx + 1, m, 1448), HijriCalc.gregorianToHijri(g, method, adj))
                }
            }
        }
    }

    @Test
    fun hijri_year_change_dhu_al_hijjah_to_muharram() {
        val len12 = HijriCalc.getDaysInMonth(1448, 12, method, adjustmentDays = 0)
        assertTrue(len12 == 29 || len12 == 30)

        val lastDayOf1448 = HijriCalc.hijriToGregorian(1448, 12, len12, method, adjustmentDays = 0)
        val firstDayOf1449 = HijriCalc.hijriToGregorian(1449, 1, 1, method, adjustmentDays = 0)

        assertEquals(lastDayOf1448.plusDays(1), firstDayOf1449)
        assertEquals(Triple(len12, 12, 1448), HijriCalc.gregorianToHijri(lastDayOf1448, method, adjustmentDays = 0))
        assertEquals(Triple(1, 1, 1449), HijriCalc.gregorianToHijri(firstDayOf1449, method, adjustmentDays = 0))
    }

    @Test
    fun gregorian_year_change_dec_to_jan_inside_rajab_1448() {
        val span = HijriCalc.getGregorianSpanForHijriMonth(1448, 7, method, adjustmentDays = 0)
        assertEquals("Dec 2026 \u2013 Jan 2027", span)

        val dec31 = LocalDate.of(2026, 12, 31)
        val jan1 = LocalDate.of(2027, 1, 1)
        val (d31, m31, y31) = HijriCalc.gregorianToHijri(dec31, method, adjustmentDays = 0)
        val (d1, m1, y1) = HijriCalc.gregorianToHijri(jan1, method, adjustmentDays = 0)
        assertEquals(7, m31)
        assertEquals(1448, y31)
        assertEquals(7, m1)
        assertEquals(1448, y1)
        assertEquals(d31 + 1, d1)
    }

    @Test
    fun relative_labels_and_after_maghrib_note() {
        val tz = TimeZone.getTimeZone("GMT+05:30")
        val today = HijriCalc.getHijriDate(parseTimestamp("2026-12-22 12:00:00", tz), tz, method = method, customOffsetDays = 0)

        assertEquals("Today", HijriCalc.formatRelativeDayLabel(1448, 7, 12, today, method, 0))
        assertEquals("Tomorrow", HijriCalc.formatRelativeDayLabel(1448, 7, 13, today, method, 0))
        assertEquals("In 5 days", HijriCalc.formatRelativeDayLabel(1448, 7, 17, today, method, 0))
        assertEquals("3 days ago", HijriCalc.formatRelativeDayLabel(1448, 7, 9, today, method, 0))

        val evening = HijriCalc.getHijriDate(parseTimestamp("2026-12-22 20:00:00", tz), tz, method = method, customOffsetDays = 0)
        assertEquals(
            "After Maghrib: Hijri date has moved to 13 Rajab; Gregorian is still 22 Dec.",
            HijriCalc.formatAfterMaghribNote(evening, LocalDate.of(2026, 12, 22))
        )
    }
}
