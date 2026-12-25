package com.example

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PrayerName
import com.example.data.reminder.SmartPrayerNotificationManager
import com.example.data.reminder.SmartPrayerNotificationReceiver
import com.example.data.util.PrayerDisplayUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JummaNotificationTest {

    @Test
    fun `friday test broadcast posts exact Jumma Prayer notification without waiting for Friday`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()

        val fridayDate = "2026-08-14" // Friday
        val intent = Intent(context, SmartPrayerNotificationReceiver::class.java).apply {
            putExtra(SmartPrayerNotificationManager.EXTRA_EVENT_TYPE, SmartPrayerNotificationManager.EVENT_TYPE_TEST)
            putExtra(SmartPrayerNotificationManager.EXTRA_PRAYER_DATE, fridayDate)
        }

        SmartPrayerNotificationReceiver().onReceive(context, intent)

        val expectedId = SmartPrayerNotificationManager.getNotificationId(PrayerName.DHUHR, fridayDate)
        val notification = shadowOf(nm).getNotification(expectedId)
        assertNotNull("Expected Friday notification to be posted", notification)
        assertEquals("Jumu'ah Prayer", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Jumu'ah prayer time has entered", notification.extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun `non-friday test broadcast posts Dhuhr Prayer notification`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()

        val thursdayDate = "2026-08-13" // Thursday
        val intent = Intent(context, SmartPrayerNotificationReceiver::class.java).apply {
            putExtra(SmartPrayerNotificationManager.EXTRA_EVENT_TYPE, SmartPrayerNotificationManager.EVENT_TYPE_TEST)
            putExtra(SmartPrayerNotificationManager.EXTRA_PRAYER_DATE, thursdayDate)
        }

        SmartPrayerNotificationReceiver().onReceive(context, intent)

        val expectedId = SmartPrayerNotificationManager.getNotificationId(PrayerName.DHUHR, thursdayDate)
        val notification = shadowOf(nm).getNotification(expectedId)
        assertNotNull("Expected Thursday notification to be posted", notification)
        assertEquals("Dhuhr Prayer", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Dhuhr prayer time has entered.", notification.extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun `notification title and body helpers only change Dhuhr on Friday`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("Jumu'ah", PrayerDisplayUtils.getLocalizedPrayerName(context, PrayerName.DHUHR, isFriday = true))
        assertEquals("Jumu'ah Prayer", PrayerDisplayUtils.getPrayerNotificationTitle(context, PrayerName.DHUHR, isFriday = true))
        assertEquals("Jumu'ah prayer time has entered", PrayerDisplayUtils.getPrayerNotificationBody(context, PrayerName.DHUHR, isFriday = true))

        assertEquals("Dhuhr", PrayerDisplayUtils.getLocalizedPrayerName(context, PrayerName.DHUHR, isFriday = false))
        assertEquals("Dhuhr Prayer", PrayerDisplayUtils.getPrayerNotificationTitle(context, PrayerName.DHUHR, isFriday = false))
        assertEquals("Dhuhr prayer time has entered.", PrayerDisplayUtils.getPrayerNotificationBody(context, PrayerName.DHUHR, isFriday = false))

        assertEquals("Fajr Prayer", PrayerDisplayUtils.getPrayerNotificationTitle(context, PrayerName.FAJR, isFriday = true))
        assertEquals("Asr Prayer", PrayerDisplayUtils.getPrayerNotificationTitle(context, PrayerName.ASR, isFriday = true))
        assertEquals("Maghrib Prayer", PrayerDisplayUtils.getPrayerNotificationTitle(context, PrayerName.MAGHRIB, isFriday = true))
        assertEquals("Isha Prayer", PrayerDisplayUtils.getPrayerNotificationTitle(context, PrayerName.ISHA, isFriday = true))
    }
}
