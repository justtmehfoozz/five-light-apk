package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.CalcMethod
import com.example.data.model.CityLocation
import com.example.data.model.HijriDate
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.repository.AppRepository
import com.example.data.util.FiveLightContextEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.SimpleTimeZone

@RunWith(RobolectricTestRunner::class)
class PrayerDayFajrRolloverTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: AppRepository
    private val mumbai = CityLocation("Mumbai", "India", 19.0760, 72.8777, 5.5, CalcMethod.KARACHI)
    private val mumbaiTz = SimpleTimeZone((5.5 * 3600000).toInt(), "GMT+05:30")

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AppRepository(db, context)
        repository.setCity(mumbai)
        repository.setCalcMethod(CalcMethod.KARACHI)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun mumbaiMillis(dateTime: String): Long {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = mumbaiTz
        }
        return sdf.parse(dateTime)!!.time
    }

    @Test
    fun prayerDayRollsOverAtFajrAcrossAllFourCheckpoints() = runBlocking {
        val aug24Night = mumbaiMillis("2026-08-24 23:59:00")
        val aug25Midnight30 = mumbaiMillis("2026-08-25 00:30:00")
        val aug25FajrMillis = repository.getPrayerTimesForDate("2026-08-25", aug25Midnight30)
            .first { it.name == PrayerName.FAJR }.timeMillis
        val justBeforeFajr = aug25FajrMillis - 60_000L
        val justAfterFajr = aug25FajrMillis + 60_000L

        // 1) 11:59 PM on Aug 24 -> prayer day is Aug 24; all 5 prayers past & tickable
        assertEquals("2026-08-24", repository.getPrayerDayDateString(aug24Night))
        val timesAug24At1159 = repository.getPrayerDayPrayerTimes(aug24Night)
            .filter { it.name != PrayerName.SUNRISE }
        assertTrue(timesAug24At1159.all { aug24Night >= it.timeMillis })

        // 2) 12:30 AM on Aug 25 -> prayer day is STILL Aug 24 (yesterday)
        assertEquals("2026-08-24", repository.getPrayerDayDateString(aug25Midnight30))
        val timesAt1230 = repository.getPrayerDayPrayerTimes(aug25Midnight30)
            .filter { it.name != PrayerName.SUNRISE }
        assertEquals(5, timesAt1230.size)
        assertTrue(timesAt1230.all { aug25Midnight30 >= it.timeMillis })

        // Tick Isha and Maghrib at 12:30 AM -> both saved under yesterday (2026-08-24)
        val ishaToggled = repository.togglePrayerCompleted(
            prayerName = PrayerName.ISHA,
            dateString = repository.getPrayerDayDateString(aug25Midnight30),
            nowMillis = aug25Midnight30
        )
        val maghribToggled = repository.togglePrayerCompleted(
            prayerName = PrayerName.MAGHRIB,
            dateString = repository.getPrayerDayDateString(aug25Midnight30),
            nowMillis = aug25Midnight30
        )
        assertTrue(ishaToggled)
        assertTrue(maghribToggled)

        val logAug24 = repository.getPrayerLogForDateDirect("2026-08-24")
        val logAug25 = repository.getPrayerLogForDateDirect("2026-08-25")
        assertNotNull(logAug24)
        assertTrue(logAug24!!.ishaCompleted)
        assertTrue(logAug24.maghribCompleted)
        assertNull(logAug25)

        // Marking future calendar day (2026-08-25) as PRAYED before Fajr must be blocked
        val futureBlocked = repository.setPrayerStatus(
            prayerName = PrayerName.FAJR,
            dateString = "2026-08-25",
            status = PrayerStatus.PRAYED,
            nowMillis = aug25Midnight30
        )
        assertFalse(futureBlocked)

        // Long-press status actions (MISSED -> PRAYED) work at 12:30 AM under yesterday
        assertTrue(
            repository.setPrayerStatus(
                prayerName = PrayerName.ASR,
                dateString = repository.getPrayerDayDateString(aug25Midnight30),
                status = PrayerStatus.MISSED,
                nowMillis = aug25Midnight30
            )
        )
        assertTrue(repository.getPrayerLogForDateDirect("2026-08-24")!!.asrMissed)

        // 3) Just before Fajr -> STILL yesterday; Isha can be unticked and re-ticked
        assertEquals("2026-08-24", repository.getPrayerDayDateString(justBeforeFajr))
        assertTrue(
            repository.togglePrayerCompleted(
                prayerName = PrayerName.ISHA,
                dateString = repository.getPrayerDayDateString(justBeforeFajr),
                nowMillis = justBeforeFajr
            )
        )
        assertFalse(repository.getPrayerLogForDateDirect("2026-08-24")!!.ishaCompleted)
        assertTrue(
            repository.togglePrayerCompleted(
                prayerName = PrayerName.ISHA,
                dateString = repository.getPrayerDayDateString(justBeforeFajr),
                nowMillis = justBeforeFajr
            )
        )
        assertTrue(repository.getPrayerLogForDateDirect("2026-08-24")!!.ishaCompleted)

        // 4) Just after Fajr -> flips automatically to today (2026-08-25)
        assertEquals("2026-08-25", repository.getPrayerDayDateString(justAfterFajr))
        assertTrue(
            repository.togglePrayerCompleted(
                prayerName = PrayerName.FAJR,
                dateString = repository.getPrayerDayDateString(justAfterFajr),
                nowMillis = justAfterFajr
            )
        )
        assertFalse(
            repository.togglePrayerCompleted(
                prayerName = PrayerName.DHUHR,
                dateString = repository.getPrayerDayDateString(justAfterFajr),
                nowMillis = justAfterFajr
            )
        )

        // Yesterday's log entries are preserved untouched; today has only Fajr ticked
        val preservedAug24 = repository.getPrayerLogForDateDirect("2026-08-24")!!
        assertTrue(preservedAug24.ishaCompleted)
        assertTrue(preservedAug24.maghribCompleted)
        assertTrue(preservedAug24.asrMissed)

        val freshAug25 = repository.getPrayerLogForDateDirect("2026-08-25")!!
        assertTrue(freshAug25.fajrCompleted)
        assertFalse(freshAug25.dhuhrCompleted)
        assertFalse(freshAug25.ishaCompleted)
    }

    @Test
    fun weeklyOverviewAnchorsToSundayAfterMidnightMondayBeforeFajr() = runBlocking {
        // Monday 2026-08-24 00:30 AM in Mumbai -> prayer day is Sunday 2026-08-23
        val monMidnight30 = mumbaiMillis("2026-08-24 00:30:00")
        val prayerDay = repository.getPrayerDayDateString(monMidnight30)
        assertEquals("2026-08-23", prayerDay)

        val prayerDayTimes = repository.getPrayerDayPrayerTimes(monMidnight30)
        val calendarTimes = repository.getPrayerTimesForDate("2026-08-24", monMidnight30)

        assertTrue(
            repository.togglePrayerCompleted(
                prayerName = PrayerName.ISHA,
                dateString = prayerDay,
                nowMillis = monMidnight30
            )
        )
        val sundayLog = repository.getPrayerLogForDateDirect("2026-08-23")!!

        val contextState = FiveLightContextEngine.computeContextState(
            fardPrayers = calendarTimes,
            hijriDate = HijriDate(10, "Rabi' al-Awwal", "ربيع الأول", 3, 1448),
            weeklyLogsMap = mapOf("2026-08-23" to sundayLog),
            nowMillis = monMidnight30,
            prayerDayDateString = prayerDay,
            prayerDayPrayers = prayerDayTimes
        )

        val days = contextState.weeklyOverview!!.days
        assertEquals("2026-08-17", days.first().dateString)
        assertEquals("2026-08-23", days.last().dateString)
        assertTrue(days.last().isToday)
        assertEquals(PrayerStatus.PRAYED, days.last().ishaStatus)
        assertEquals(PrayerStatus.NEEDS_INPUT, days.last().fajrStatus)
    }
}
