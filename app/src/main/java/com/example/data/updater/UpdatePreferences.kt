package com.example.data.updater

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UpdatePreferences private constructor(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _isUpdateAvailable = MutableStateFlow(getIsUpdateAvailable())
    val isUpdateAvailable: StateFlow<Boolean> = _isUpdateAvailable.asStateFlow()

    private val _isSnoozedBadgeVisible = MutableStateFlow(computeSnoozedBadgeVisible())
    val isSnoozedBadgeVisible: StateFlow<Boolean> = _isSnoozedBadgeVisible.asStateFlow()

    private val _targetVersionCode = MutableStateFlow(getAvailableVersionCode())
    val targetVersionCode: StateFlow<Long> = _targetVersionCode.asStateFlow()

    private val _targetVersionName = MutableStateFlow(getAvailableVersionName())
    val targetVersionName: StateFlow<String> = _targetVersionName.asStateFlow()

    private fun computeSnoozedBadgeVisible(): Boolean {
        val available = prefs.getBoolean(KEY_UPDATE_AVAILABLE, false)
        val snoozedVer = prefs.getString(KEY_SNOOZED_VERSION, "").orEmpty()
        val availableVer = prefs.getString(KEY_AVAILABLE_VERSION_NAME, "").orEmpty()
        return available && snoozedVer.isNotBlank() && snoozedVer == availableVer
    }

    fun getIsUpdateAvailable(): Boolean {
        return prefs.getBoolean(KEY_UPDATE_AVAILABLE, false)
    }

    fun getAvailableVersionCode(): Long {
        return prefs.getLong(KEY_AVAILABLE_VERSION_CODE, -1L)
    }

    fun getAvailableVersionName(): String {
        return prefs.getString(KEY_AVAILABLE_VERSION_NAME, "").orEmpty()
    }

    fun getLastNotifiedVersionCode(): Long {
        return prefs.getLong(KEY_LAST_NOTIFIED_VERSION_CODE, -1L)
    }

    fun getLastAutoCheckTime(): Long {
        return prefs.getLong(KEY_LAST_AUTO_CHECK_TIME, 0L)
    }

    fun markAutoCheckAttempted(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_AUTO_CHECK_TIME, nowMs).apply()
    }

    fun shouldAutoCheck(nowMs: Long = System.currentTimeMillis()): Boolean {
        val last = getLastAutoCheckTime()
        if (last <= 0L) return true
        return (nowMs - last) >= AUTO_CHECK_INTERVAL_MS
    }

    fun getLastDismissedTime(): Long {
        return prefs.getLong(KEY_LAST_DISMISSED_TIME, 0L)
    }

    fun getSnoozeCount(): Int {
        return prefs.getInt(KEY_SNOOZE_COUNT, 0)
    }

    fun getSnoozedVersion(): String {
        return prefs.getString(KEY_SNOOZED_VERSION, "").orEmpty()
    }

    /**
     * Records a "Remind me later" dismissal for [versionName].
     * Resets count if [versionName] differs from the previously snoozed release.
     */
    fun recordDismissal(versionName: String, nowMs: Long = System.currentTimeMillis()) {
        val prevVersion = getSnoozedVersion()
        val nextCount = if (prevVersion == versionName) getSnoozeCount() + 1 else 1
        prefs.edit()
            .putString(KEY_SNOOZED_VERSION, versionName)
            .putInt(KEY_SNOOZE_COUNT, nextCount)
            .putLong(KEY_LAST_DISMISSED_TIME, nowMs)
            .apply()
        _isSnoozedBadgeVisible.value = computeSnoozedBadgeVisible()
    }

    /**
     * Immediately resets snooze state when a newer release version is published.
     */
    fun resetSnoozeIfNewVersion(latestVersionName: String) {
        val snoozedVer = getSnoozedVersion()
        if (latestVersionName.isNotBlank() && snoozedVer.isNotBlank() && snoozedVer != latestVersionName) {
            prefs.edit()
                .putString(KEY_SNOOZED_VERSION, "")
                .putInt(KEY_SNOOZE_COUNT, 0)
                .putLong(KEY_LAST_DISMISSED_TIME, 0L)
                .apply()
            _isSnoozedBadgeVisible.value = false
        }
    }

    /**
     * Clears snooze and badge when the installed app matches or exceeds the available release.
     */
    fun clearIfInstalledUpToDate(installedVersionCode: Long) {
        val availableCode = getAvailableVersionCode()
        if (availableCode > 0L && installedVersionCode >= availableCode) {
            clearUpdateAvailable()
        }
    }

    /**
     * Evaluates version-aware snooze timing:
     * - New version (different from snoozedVersion): resets snoozeCount and returns true.
     * - 1st–2nd dismissal for same version: wait 24 hours.
     * - 3+ dismissals for same version: wait 7 days.
     */
    fun shouldShowPopupFor(latestVersionName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val snoozedVer = getSnoozedVersion()
        if (latestVersionName.isNotBlank() && snoozedVer != latestVersionName) {
            if (snoozedVer.isNotBlank()) {
                resetSnoozeIfNewVersion(latestVersionName)
            }
            return true
        }
        val count = getSnoozeCount()
        if (count <= 0) return true
        val waitMs = if (count >= 3) LONG_SNOOZE_MS else SHORT_SNOOZE_MS
        val elapsed = nowMs - getLastDismissedTime()
        return elapsed >= waitMs
    }

    fun setUpdateAvailable(isAvailable: Boolean, versionCode: Long = -1L, versionName: String = "") {
        val editor = prefs.edit()
            .putBoolean(KEY_UPDATE_AVAILABLE, isAvailable)
            .putLong(KEY_AVAILABLE_VERSION_CODE, versionCode)
            .putString(KEY_AVAILABLE_VERSION_NAME, versionName)

        if (isAvailable) {
            val snoozedVer = getSnoozedVersion()
            if (versionName.isNotBlank() && snoozedVer.isNotBlank() && snoozedVer != versionName) {
                editor
                    .putString(KEY_SNOOZED_VERSION, "")
                    .putInt(KEY_SNOOZE_COUNT, 0)
                    .putLong(KEY_LAST_DISMISSED_TIME, 0L)
            }
        } else {
            editor
                .putString(KEY_SNOOZED_VERSION, "")
                .putInt(KEY_SNOOZE_COUNT, 0)
                .putLong(KEY_LAST_DISMISSED_TIME, 0L)
        }
        editor.apply()

        _isUpdateAvailable.value = isAvailable
        _targetVersionCode.value = versionCode
        _targetVersionName.value = versionName
        _isSnoozedBadgeVisible.value = computeSnoozedBadgeVisible()
    }

    /**
     * Clears the available/snooze flags without removing the persisted target version so
     * the Home header can still play the just-updated pill removal animation before clearing.
     */
    fun clearAvailableFlagKeepTarget() {
        prefs.edit()
            .putBoolean(KEY_UPDATE_AVAILABLE, false)
            .putString(KEY_SNOOZED_VERSION, "")
            .putInt(KEY_SNOOZE_COUNT, 0)
            .putLong(KEY_LAST_DISMISSED_TIME, 0L)
            .apply()
        _isUpdateAvailable.value = false
        _isSnoozedBadgeVisible.value = false
    }

    /**
     * One-time cleanup on launch to discard any leftover pending update target written by the
     * removed debug simulator (which never recorded KEY_LAST_NOTIFIED_VERSION_CODE).
     * Real GitHub releases always record KEY_LAST_NOTIFIED_VERSION_CODE == available versionCode.
     */
    fun discardUnnotifiedSimulatedTargetOnce() {
        if (prefs.getBoolean(KEY_SIMULATOR_CLEANUP_DONE, false)) {
            return
        }
        val availableCode = getAvailableVersionCode()
        val lastNotifiedCode = getLastNotifiedVersionCode()
        if (availableCode > 0L && lastNotifiedCode != availableCode) {
            clearUpdateAvailable()
        }
        prefs.edit().putBoolean(KEY_SIMULATOR_CLEANUP_DONE, true).apply()
    }

    fun setLastNotifiedVersionCode(versionCode: Long) {
        prefs.edit()
            .putLong(KEY_LAST_NOTIFIED_VERSION_CODE, versionCode)
            .apply()
    }

    fun clearUpdateAvailable() {
        setUpdateAvailable(false, -1L, "")
    }

    companion object {
        private const val PREFS_NAME = "fivelight_update_prefs"
        private const val KEY_UPDATE_AVAILABLE = "key_update_available"
        private const val KEY_AVAILABLE_VERSION_CODE = "key_available_version_code"
        private const val KEY_AVAILABLE_VERSION_NAME = "key_available_version_name"
        private const val KEY_LAST_NOTIFIED_VERSION_CODE = "key_last_notified_version_code"
        private const val KEY_LAST_AUTO_CHECK_TIME = "key_last_auto_check_time"
        private const val KEY_LAST_DISMISSED_TIME = "key_last_dismissed_time"
        private const val KEY_SNOOZE_COUNT = "key_snooze_count"
        private const val KEY_SNOOZED_VERSION = "key_snoozed_version"
        private const val KEY_SIMULATOR_CLEANUP_DONE = "key_simulator_cleanup_done"

        const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val SHORT_SNOOZE_MS = 24L * 60L * 60L * 1000L
        const val LONG_SNOOZE_MS = 7L * 24L * 60L * 60L * 1000L

        @Volatile
        private var instance: UpdatePreferences? = null

        fun getInstance(context: Context): UpdatePreferences {
            return instance ?: synchronized(this) {
                instance ?: UpdatePreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
