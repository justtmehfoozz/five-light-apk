package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.DhikrHistoryEntity
import com.example.data.model.DhikrPreset
import com.example.data.repository.AppRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasbeehLifetimeCountTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: AppRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("fivelight_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AppRepository(db, context)
    }

    @After
    fun tearDown() {
        db.close()
        context.getSharedPreferences("fivelight_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `one-time init uses all history rows beyond 50 and avoids double counting active target rounds`() = runTest {
        // Insert 55 completed SubhanAllah sessions (exceeds the 50-row UI query limit)
        for (i in 1..55) {
            db.dhikrHistoryDao().insertDhikrHistory(
                DhikrHistoryEntity(
                    timestamp = 1_000L + i,
                    dhikrName = "SubhanAllah",
                    arabicText = "سُبْحَانَ اللَّهِ",
                    countCompleted = 33,
                    target = 33,
                    syncId = "sub_$i"
                )
            )
        }
        // Active SubhanAllah sits at 33 (same as completed target round -> must NOT double count)
        repository.saveDhikrCount("subhanallah", 33)
        repository.saveDhikrTarget("subhanallah", 33)

        // Completed Alhamdulillah (33/33) plus 7 extra taps past target (active = 40 -> only +7 unfinished)
        db.dhikrHistoryDao().insertDhikrHistory(
            DhikrHistoryEntity(
                timestamp = 2_000L,
                dhikrName = "Alhamdulillah",
                arabicText = "الْحَمْدُ لِلَّهِ",
                countCompleted = 33,
                target = 33,
                syncId = "alham_1"
            )
        )
        repository.saveDhikrCount("alhamdulillah", 40)
        repository.saveDhikrTarget("alhamdulillah", 33)

        // Unfinished Allahu Akbar with no history (12/33 -> +12)
        repository.saveDhikrCount("allahuakbar", 12)
        repository.saveDhikrTarget("allahuakbar", 33)

        // Previously deleted custom dhikr present only in history
        db.dhikrHistoryDao().insertDhikrHistory(
            DhikrHistoryEntity(
                timestamp = 3_000L,
                dhikrName = "Ya Latif",
                arabicText = "يَا لَطِيفُ",
                countCompleted = 100,
                target = 100,
                syncId = "custom_old_1"
            )
        )

        repository.initializeLifetimeDhikrCountsIfNeeded()

        val counts = repository.lifetimeDhikrCounts.value
        assertTrue(repository.isLifetimeDhikrInitialized())
        assertEquals(55L * 33L, counts["subhanallah"]) // 1815, NOT 1848
        assertEquals(40L, counts["alhamdulillah"])     // 33 + 7, NOT 73
        assertEquals(12L, counts["allahuakbar"])       // unfinished included
        assertEquals(100L, counts["legacy_ya_latif"])  // deleted custom history preserved
        assertEquals("Ya Latif", repository.lifetimeDhikrLabels.value["legacy_ya_latif"])

        // Running initialization a second time must never double count
        repository.initializeLifetimeDhikrCountsIfNeeded()
        val countsAfterSecondInit = repository.lifetimeDhikrCounts.value
        assertEquals(1815L, countsAfterSecondInit["subhanallah"])
        assertEquals(40L, countsAfterSecondInit["alhamdulillah"])
        assertEquals(12L, countsAfterSecondInit["allahuakbar"])
        assertEquals(100L, countsAfterSecondInit["legacy_ya_latif"])
    }

    @Test
    fun `reset, clearing history, and deleting custom dhikr do not reduce lifetime totals`() = runTest {
        val customPreset = DhikrPreset(
            id = "custom_12345",
            nameEnglish = "HasbunAllah",
            nameArabic = "حَسْبُنَا اللَّهُ",
            translation = "Allah is sufficient for us",
            defaultTarget = 33,
            isCustom = true
        )
        repository.addCustomDhikr(customPreset)

        // Count 5 unfinished taps of custom dhikr
        repeat(5) {
            repository.incrementLifetimeDhikrCount(customPreset, notifySync = false)
            repository.saveDhikrCount(customPreset.id, it + 1)
        }
        assertEquals(5L, repository.lifetimeDhikrCounts.value[customPreset.id])

        // Record a history entry and reset active count
        repository.recordDhikrCompletion(customPreset, 5, 33)
        repository.saveDhikrCount(customPreset.id, 0)
        assertEquals(5L, repository.lifetimeDhikrCounts.value[customPreset.id])

        // Clear all session history rows
        db.dhikrHistoryDao().clearHistory()
        assertEquals(5L, repository.lifetimeDhikrCounts.value[customPreset.id])

        // Delete the custom dhikr preset -> count and label must remain
        repository.deleteCustomDhikr(customPreset.id)
        assertEquals(5L, repository.lifetimeDhikrCounts.value[customPreset.id])
        assertEquals("HasbunAllah", repository.lifetimeDhikrLabels.value[customPreset.id])
    }

    @Test
    fun `remote merge and backup restore use per-dhikr max and never double count`() = runTest {
        // Local device has SubhanAllah 660, custom_a 50
        val remoteCountsFirst = mapOf(
            "subhanallah" to 660L,
            "alhamdulillah" to 120L,
            "custom_a" to 50L
        )
        val remoteLabels = mapOf(
            "subhanallah" to "SubhanAllah",
            "alhamdulillah" to "Alhamdulillah",
            "custom_a" to "Istighfar"
        )

        // Restoring backup onto fresh device with matching history must mark initialized and never double count
        db.dhikrHistoryDao().insertDhikrHistory(
            DhikrHistoryEntity(
                timestamp = 1_000L,
                dhikrName = "SubhanAllah",
                arabicText = "سُبْحَانَ اللَّهِ",
                countCompleted = 33,
                target = 33,
                syncId = "hist_1"
            )
        )
        repository.applyTasbeehStateFromRemote(
            customPresets = emptyList(),
            customTargets = emptyList(),
            activeCounts = mapOf("subhanallah" to 33),
            activeTargets = mapOf("subhanallah" to 33),
            timestamp = 2_000L,
            lifetimeCounts = remoteCountsFirst,
            lifetimeLabels = remoteLabels
        )
        assertTrue(repository.isLifetimeDhikrInitialized())

        // Subsequent init pass must NOT add hist_1 (33) on top of 660
        repository.initializeLifetimeDhikrCountsIfNeeded()
        assertEquals(660L, repository.lifetimeDhikrCounts.value["subhanallah"])

        // Restoring the exact same backup again must NOT double count
        repository.applyTasbeehStateFromRemote(
            customPresets = emptyList(),
            customTargets = emptyList(),
            activeCounts = emptyMap(),
            activeTargets = emptyMap(),
            timestamp = 2_000L,
            lifetimeCounts = remoteCountsFirst,
            lifetimeLabels = remoteLabels
        )
        assertEquals(660L, repository.lifetimeDhikrCounts.value["subhanallah"])
        assertEquals(120L, repository.lifetimeDhikrCounts.value["alhamdulillah"])
        assertEquals(50L, repository.lifetimeDhikrCounts.value["custom_a"])

        // Restoring an older backup with lower values and one higher key takes per-dhikr max
        val secondDeviceCounts = mapOf(
            "subhanallah" to 400L,   // lower than 660 -> keep 660
            "alhamdulillah" to 300L, // higher than 120 -> update to 300
            "custom_b" to 75L        // new key -> add 75
        )
        repository.applyTasbeehStateFromRemote(
            customPresets = emptyList(),
            customTargets = emptyList(),
            activeCounts = emptyMap(),
            activeTargets = emptyMap(),
            timestamp = 1_500L,
            lifetimeCounts = secondDeviceCounts,
            lifetimeLabels = mapOf("custom_b" to "Durood")
        )
        assertEquals(660L, repository.lifetimeDhikrCounts.value["subhanallah"])
        assertEquals(300L, repository.lifetimeDhikrCounts.value["alhamdulillah"])
        assertEquals(50L, repository.lifetimeDhikrCounts.value["custom_a"])
        assertEquals(75L, repository.lifetimeDhikrCounts.value["custom_b"])
        assertEquals("Durood", repository.lifetimeDhikrLabels.value["custom_b"])
    }
}
