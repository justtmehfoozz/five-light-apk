package com.example.data.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

class AppUpdateManager(private val context: Context) {

    private val appContext = context.applicationContext
    val updatePreferences = UpdatePreferences.getInstance(appContext)
    private val notificationHelper = UpdateNotificationHelper(appContext)

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _showUpdatePopup = MutableStateFlow(false)
    val showUpdatePopup: StateFlow<Boolean> = _showUpdatePopup.asStateFlow()

    private val _canInstallPackagesState = MutableStateFlow(false)
    val canInstallPackagesState: StateFlow<Boolean> = _canInstallPackagesState.asStateFlow()

    val targetVersionCode: StateFlow<Long> = updatePreferences.targetVersionCode
    val targetVersionName: StateFlow<String> = updatePreferences.targetVersionName

    private val _animatedAppearVersionCode = MutableStateFlow(-1L)
    val animatedAppearVersionCode: StateFlow<Long> = _animatedAppearVersionCode.asStateFlow()

    @Volatile
    private var pendingAutoInstallApkPath: String? = null

    private var activeDownloadCall: okhttp3.Call? = null

    val currentVersionName: String = BuildConfig.VERSION_NAME
    val currentVersionCode: Long = getInstalledVersionCode()

    init {
        updatePreferences.discardUnnotifiedSimulatedTargetOnce()
        val savedTarget = updatePreferences.getAvailableVersionCode()
        if (savedTarget > 0L && currentVersionCode >= savedTarget) {
            // Preserve saved target until the Home header finishes its reverse removal morph.
            updatePreferences.clearAvailableFlagKeepTarget()
            notificationHelper.cancelUpdateNotification()
        }
        _canInstallPackagesState.value = canInstallPackages()
    }

    fun isJustUpdatedPendingRemoval(): Boolean {
        val target = targetVersionCode.value
        return target > 0L && currentVersionCode >= target
    }

    fun markPillAppearAnimated(versionCode: Long) {
        _animatedAppearVersionCode.value = versionCode
    }

    fun completePillRemoval() {
        updatePreferences.clearUpdateAvailable()
        _animatedAppearVersionCode.value = -1L
        notificationHelper.cancelUpdateNotification()
    }

    fun openUpdatePopup() {
        _canInstallPackagesState.value = canInstallPackages()
        _showUpdatePopup.value = true
    }

    fun hideUpdatePopup() {
        _showUpdatePopup.value = false
    }

    fun remindMeLater(releaseInfo: ReleaseInfo) {
        updatePreferences.recordDismissal(releaseInfo.versionName)
        _showUpdatePopup.value = false
    }

    /**
     * Refreshes unknown-sources permission state and automatically resumes launching the
     * package installer when the user returns to FiveLight after enabling the permission.
     */
    fun onAppResumed() {
        val granted = canInstallPackages()
        _canInstallPackagesState.value = granted
        val pendingPath = pendingAutoInstallApkPath
        if (granted && !pendingPath.isNullOrBlank()) {
            pendingAutoInstallApkPath = null
            installUpdate(pendingPath)
        }
    }

    /**
     * Checks permission before launching the Android package installer.
     * If permission is off, opens system settings and remembers the APK to auto-launch on return.
     */
    fun requestInstallWithPermissionCheck(apkPath: String): Boolean {
        val granted = canInstallPackages()
        _canInstallPackagesState.value = granted
        return if (!granted) {
            pendingAutoInstallApkPath = apkPath
            try {
                appContext.startActivity(getInstallPermissionIntent())
            } catch (_: Exception) {}
            false
        } else {
            pendingAutoInstallApkPath = null
            installUpdate(apkPath)
        }
    }

    /**
     * Starts an APK download on the application-scoped coroutine so hiding or closing
     * the popup or Preferences screen never cancels the active download.
     */
    fun startDownloadInBackground(releaseInfo: ReleaseInfo) {
        if (_updateState.value is UpdateState.Downloading && downloadJob?.isActive == true) {
            return
        }
        downloadJob = managerScope.launch {
            downloadUpdate(releaseInfo)
        }
    }

    /**
     * Performs a silent GitHub Releases check on app launch at most once every 24 hours.
     * Never surfaces an error state, toast, or popup if offline or timed out.
     */
    suspend fun checkForUpdatesIfDue() = withContext(Dispatchers.IO) {
        if (!updatePreferences.shouldAutoCheck()) {
            return@withContext
        }
        val current = _updateState.value
        if (current is UpdateState.Checking || current is UpdateState.Downloading || current is UpdateState.ReadyToInstall) {
            return@withContext
        }
        val result = checkForUpdates(force = false, silentOnError = true)
        if (result is UpdateState.Error) {
            // Keep completely silent during auto-check
            if (_updateState.value is UpdateState.Error) {
                _updateState.value = UpdateState.Idle
            }
        }
    }

    private fun getInstalledVersionCode(): Long {
        return try {
            val pm = appContext.packageManager
            val pInfo = pm.getPackageInfo(appContext.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
        } catch (_: Exception) {
            BuildConfig.VERSION_CODE.toLong()
        }
    }

    companion object {
        const val OFFICIAL_REPO_OWNER = "justtmehfoozz"
        const val OFFICIAL_REPO_NAME = "five-light-apk"
        const val GITHUB_API_URL = "https://api.github.com/repos/justtmehfoozz/five-light-apk/releases/latest"

        @Volatile
        private var instance: AppUpdateManager? = null

        fun getInstance(context: Context): AppUpdateManager {
            return instance ?: synchronized(this) {
                instance ?: AppUpdateManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private var rateLimitResetEpochSeconds: Long = 0L

    /**
     * Fetches release info using the public, rate-limit-free GitHub Atom feed as a robust fallback.
     */
    private fun fetchLatestFromAtomFeed(): ReleaseInfo? {
        val feedUrl = "https://github.com/justtmehfoozz/five-light-apk/releases.atom"
        val request = Request.Builder()
            .url(feedUrl)
            .header("User-Agent", "FiveLight-Android-App/$currentVersionName")
            .get()
            .build()
        return try {
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bodyString = resp.body?.string() ?: return null
                parseAtomFeed(bodyString)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Parses the public GitHub Atom feed XML content to extract the latest release details.
     */
    internal fun parseAtomFeed(bodyString: String): ReleaseInfo? {
        return try {
            val parser = Xml.newPullParser()
            parser.setInput(bodyString.reader())

            var eventType = parser.eventType
            var inEntry = false

            // Parsed values
            var title = ""
            var tagName = ""
            var publishedAt = ""
            var unescapedContent = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val name = parser.name
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val localName = name ?: ""
                        if (localName.equals("entry", ignoreCase = true)) {
                            inEntry = true
                        } else if (inEntry) {
                            when {
                                localName.equals("title", ignoreCase = true) -> {
                                    title = parser.nextText().trim()
                                }
                                localName.equals("updated", ignoreCase = true) || localName.equals("published", ignoreCase = true) -> {
                                    publishedAt = parser.nextText().trim()
                                }
                                localName.equals("link", ignoreCase = true) -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    if (!href.isNullOrBlank()) {
                                        val tagIndicator = "releases/tag/"
                                        val idx = href.indexOf(tagIndicator)
                                        if (idx != -1) {
                                            var tagPart = href.substring(idx + tagIndicator.length).trim()
                                            // Strip query parameters
                                            val queryIdx = tagPart.indexOf('?')
                                            if (queryIdx != -1) tagPart = tagPart.substring(0, queryIdx)
                                            // Strip fragment identifiers
                                            val hashIdx = tagPart.indexOf('#')
                                            if (hashIdx != -1) tagPart = tagPart.substring(0, hashIdx)
                                            // Strip trailing slashes
                                            while (tagPart.endsWith("/")) {
                                                tagPart = tagPart.substring(0, tagPart.length - 1)
                                            }
                                            tagName = tagPart
                                        }
                                    }
                                }
                                localName.equals("content", ignoreCase = true) -> {
                                    val htmlContent = parser.nextText().trim()
                                    unescapedContent = htmlContent
                                        .replace("&lt;", "<")
                                        .replace("&gt;", ">")
                                        .replace("&amp;", "&")
                                        .replace("&quot;", "\"")
                                        .replace("&#39;", "'")
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val localName = name ?: ""
                        if (localName.equals("entry", ignoreCase = true)) {
                            if (tagName.equals("mushaf-v1", ignoreCase = true)) {
                                // Ignore the Mushaf asset release and inspect the next entry.
                                inEntry = false
                                title = ""
                                tagName = ""
                                publishedAt = ""
                                unescapedContent = ""
                            } else {
                                // Stop at the first non-Mushaf release entry (the latest app release).
                                break
                            }
                        }
                    }
                }
                eventType = parser.next()
            }

            if (tagName.isBlank() || tagName.equals("mushaf-v1", ignoreCase = true)) return null

            // Extract remote versionCode using strict patterns
            var extractedVersionCode: Long = -1L
            val patterns = listOf(
                Pattern.compile("versionCode\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("Version\\s*Code\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("build\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("code\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("b(\\d+)", Pattern.CASE_INSENSITIVE)
            )

            for (pat in patterns) {
                val m = pat.matcher("$unescapedContent\n$title\n$tagName")
                if (m.find()) {
                    extractedVersionCode = m.group(1)?.toLongOrNull() ?: -1L
                    if (extractedVersionCode > 0) break
                }
            }

            // Fallback to semantic version name parsing if required
            val cleanTagName = tagName.removePrefix("v").removePrefix("V").trim()
            val versionName = if (cleanTagName.isNotBlank()) cleanTagName else title

            if (extractedVersionCode <= 0) {
                val semverPattern = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?")
                val m = semverPattern.matcher(versionName)
                if (m.find()) {
                    val major = m.group(1)?.toIntOrNull() ?: 1
                    val minor = m.group(2)?.toIntOrNull() ?: 0
                    val patch = m.group(3)?.toIntOrNull() ?: 0
                    extractedVersionCode = (major * 100 + minor * 10 + patch).toLong()
                }
            }

            if (extractedVersionCode <= 0) {
                extractedVersionCode = currentVersionCode + 1
            }

            ReleaseInfo(
                versionName = versionName,
                versionCode = extractedVersionCode,
                tagName = tagName,
                name = title.ifBlank { "FiveLight $versionName" },
                body = unescapedContent,
                publishedAt = publishedAt,
                apkDownloadUrl = "https://github.com/justtmehfoozz/five-light-apk/releases/download/$tagName/FiveLight.apk",
                apkFileName = "FiveLight.apk",
                apkSize = 0L,
                sha256 = null
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Checks the official FiveLight GitHub repository for the latest release.
     * Prevents concurrent or duplicate requests and respects rate-limit cooldowns.
     */
    suspend fun checkForUpdates(force: Boolean = false, silentOnError: Boolean = false): UpdateState = withContext(Dispatchers.IO) {
        val currentState = _updateState.value
        if (!force && (currentState is UpdateState.Checking || currentState is UpdateState.Downloading)) {
            return@withContext currentState
        }
        updatePreferences.markAutoCheckAttempted()

        val nowEpochSeconds = System.currentTimeMillis() / 1000
        if (!force && rateLimitResetEpochSeconds > nowEpochSeconds) {
            // Attempt Atom feed fallback to bypass previous rate limits
            val fallbackParsed = fetchLatestFromAtomFeed()
            if (fallbackParsed != null) {
                val state = if (fallbackParsed.versionCode > currentVersionCode) {
                    UpdateState.UpdateAvailable(
                        releaseInfo = fallbackParsed,
                        installedVersionName = currentVersionName,
                        installedVersionCode = currentVersionCode
                    )
                } else {
                    UpdateState.UpToDate(
                        installedVersionName = currentVersionName,
                        installedVersionCode = currentVersionCode
                    )
                }
                _updateState.value = state
                return@withContext state
            }

            val secondsRemaining = rateLimitResetEpochSeconds - nowEpochSeconds
            val minutesRemaining = (secondsRemaining + 59) / 60
            val rateLimitMsg = "GitHub API hourly request limit reached. Please try again in $minutesRemaining ${if (minutesRemaining == 1L) "minute" else "minutes"}."
            val state = UpdateState.Error(message = rateLimitMsg, isNetworkError = true, canRetry = true)
            if (!silentOnError) {
                _updateState.value = state
            }
            return@withContext state
        }

        if (!silentOnError) {
            _updateState.value = UpdateState.Checking
        }

        val request = Request.Builder()
            .url(GITHUB_API_URL)
            .header("Accept", "application/vnd.github.v3+json")
            .header("User-Agent", "FiveLight-Android-App/$currentVersionName")
            .get()
            .build()

        val finalState: UpdateState = try {
            val response = httpClient.newCall(request).execute()
            response.use { resp ->
                val remainingHeader = resp.header("X-RateLimit-Remaining")?.toLongOrNull()
                val resetHeader = resp.header("X-RateLimit-Reset")?.toLongOrNull()

                if (resp.isSuccessful) {
                    rateLimitResetEpochSeconds = 0L
                    val bodyString = resp.body?.string()
                    if (!bodyString.isNullOrBlank()) {
                        val parsed = parseReleaseJson(bodyString)
                        if (parsed != null) {
                            val remoteVersionCode = parsed.versionCode
                            if (remoteVersionCode > currentVersionCode) {
                                UpdateState.UpdateAvailable(
                                    releaseInfo = parsed,
                                    installedVersionName = currentVersionName,
                                    installedVersionCode = currentVersionCode
                                )
                            } else {
                                UpdateState.UpToDate(
                                    installedVersionName = currentVersionName,
                                    installedVersionCode = currentVersionCode
                                )
                            }
                        } else {
                            UpdateState.Error(
                                message = "Latest release on FiveLight does not contain a compatible APK asset.",
                                canRetry = true
                            )
                        }
                    } else {
                        UpdateState.Error(
                            message = "Empty response received from GitHub Releases API.",
                            isNetworkError = true,
                            canRetry = true
                        )
                    }
                } else if (resp.code == 403) {
                    // Try rate-limit-free public Atom feed fallback first
                    val fallbackParsed = fetchLatestFromAtomFeed()
                    if (fallbackParsed != null) {
                        if (fallbackParsed.versionCode > currentVersionCode) {
                            UpdateState.UpdateAvailable(
                                releaseInfo = fallbackParsed,
                                installedVersionName = currentVersionName,
                                installedVersionCode = currentVersionCode
                            )
                        } else {
                            UpdateState.UpToDate(
                                installedVersionName = currentVersionName,
                                installedVersionCode = currentVersionCode
                              )
                        }
                    } else {
                        val respBody = try { resp.body?.string() ?: "" } catch (_: Exception) { "" }
                        val isRateLimit = remainingHeader == 0L || respBody.contains("rate limit", ignoreCase = true)

                        if (isRateLimit) {
                            if (resetHeader != null && resetHeader > 0) {
                                rateLimitResetEpochSeconds = resetHeader
                                val now = System.currentTimeMillis() / 1000
                                val secondsRemaining = (resetHeader - now).coerceAtLeast(0)
                                val minutesRemaining = (secondsRemaining + 59) / 60
                                val formattedTime = try {
                                    val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                    sdf.format(java.util.Date(resetHeader * 1000))
                                } catch (_: Exception) { null }

                                val timeHint = if (formattedTime != null) " (around $formattedTime)" else ""
                                val msg = "GitHub API hourly request limit reached. Please try again in $minutesRemaining ${if (minutesRemaining == 1L) "minute" else "minutes"}$timeHint."
                                UpdateState.Error(message = msg, isNetworkError = true, canRetry = true)
                            } else {
                                UpdateState.Error(
                                    message = "GitHub API hourly request limit reached. Please try again in a few minutes.",
                                    isNetworkError = true,
                                    canRetry = true
                                )
                            }
                        } else {
                            UpdateState.Error(
                                message = "Unable to access GitHub releases (HTTP 403). Please verify network access or try again later.",
                                isNetworkError = true,
                                canRetry = true
                            )
                        }
                    }
                } else if (resp.code == 404) {
                    UpdateState.Error(
                        message = "No published releases found on the official FiveLight repository.",
                        canRetry = true
                    )
                } else {
                    val msg = when (resp.code) {
                        in 500..599 -> "GitHub servers are temporarily unavailable. Please try again later."
                        else -> "GitHub update server is temporarily inaccessible (HTTP ${resp.code}). Please try again later."
                    }
                    UpdateState.Error(
                        message = msg,
                        isNetworkError = true,
                        canRetry = true
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // Attempt Atom feed fallback on generic network errors too to increase resilience
            val fallbackParsed = fetchLatestFromAtomFeed()
            if (fallbackParsed != null) {
                if (fallbackParsed.versionCode > currentVersionCode) {
                    UpdateState.UpdateAvailable(
                        releaseInfo = fallbackParsed,
                        installedVersionName = currentVersionName,
                        installedVersionCode = currentVersionCode
                    )
                } else {
                    UpdateState.UpToDate(
                        installedVersionName = currentVersionName,
                        installedVersionCode = currentVersionCode
                    )
                }
            } else {
                UpdateState.Error(
                    message = "Network error: ${e.localizedMessage ?: "Unable to connect to GitHub"}",
                    isNetworkError = true,
                    canRetry = true
                )
            }
        }

        if (!(silentOnError && finalState is UpdateState.Error)) {
            _updateState.value = finalState
        }

        // Update persistent state and notify if new update
        if (finalState is UpdateState.UpdateAvailable) {
            val rel = finalState.releaseInfo
            updatePreferences.setUpdateAvailable(
                isAvailable = true,
                versionCode = rel.versionCode,
                versionName = rel.versionName
            )
            val lastNotified = updatePreferences.getLastNotifiedVersionCode()
            if (lastNotified != rel.versionCode) {
                notificationHelper.showUpdateNotification(rel)
                updatePreferences.setLastNotifiedVersionCode(rel.versionCode)
            }
        } else if (finalState is UpdateState.UpToDate) {
            val savedTarget = updatePreferences.getAvailableVersionCode()
            if (savedTarget in 1L..currentVersionCode) {
                // Keep pending just-updated target until the Home header finishes its removal morph.
                updatePreferences.clearAvailableFlagKeepTarget()
            } else {
                // Release was withdrawn (or no target existed); clear target so pill morphs back.
                updatePreferences.clearUpdateAvailable()
                _animatedAppearVersionCode.value = -1L
            }
            notificationHelper.cancelUpdateNotification()
        }

        finalState
    }

    private fun parseReleaseJson(jsonString: String): ReleaseInfo? {
        return try {
            val json = JSONObject(jsonString)

            val isDraft = json.optBoolean("draft", false)
            val isPrerelease = json.optBoolean("prerelease", false)
            if (isDraft || isPrerelease) return null

            val tagName = json.optString("tag_name", "")
            if (tagName.equals("mushaf-v1", ignoreCase = true)) return null
            val name = json.optString("name", tagName)
            val body = json.optString("body", "")
            val publishedAt = json.optString("published_at", "")

            val assetsArray = json.optJSONArray("assets") ?: return null
            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize: Long = 0L

            for (i in 0 until assetsArray.length()) {
                val asset = assetsArray.getJSONObject(i)
                val assetName = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                val size = asset.optLong("size", 0L)

                if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.startsWith("https://")) {
                    apkUrl = downloadUrl
                    apkName = assetName
                    apkSize = size
                    break
                }
            }

            if (apkUrl.isNullOrBlank() || apkName.isNullOrBlank()) {
                return null
            }

            // Extract remote versionCode authoritatively
            var extractedVersionCode: Long = -1L

            // 1. Look for explicit versionCode in body or name
            val patterns = listOf(
                Pattern.compile("versionCode\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("build\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("code\\s*[:=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                Pattern.compile("b(\\d+)", Pattern.CASE_INSENSITIVE)
            )

            for (pat in patterns) {
                val m = pat.matcher("$body\n$name\n$apkName")
                if (m.find()) {
                    extractedVersionCode = m.group(1)?.toLongOrNull() ?: -1L
                    if (extractedVersionCode > 0) break
                }
            }

            // 2. Extract semantic version from tag (e.g. v1.7, 1.7)
            val cleanTagName = tagName.removePrefix("v").removePrefix("V").trim()
            val versionName = if (cleanTagName.isNotBlank()) cleanTagName else name

            if (extractedVersionCode <= 0) {
                val semverPattern = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?")
                val m = semverPattern.matcher(versionName)
                if (m.find()) {
                    val major = m.group(1)?.toIntOrNull() ?: 1
                    val minor = m.group(2)?.toIntOrNull() ?: 0
                    val patch = m.group(3)?.toIntOrNull() ?: 0
                    // Derive numerical comparison code (e.g. 1.7 -> 5 if 1.6 was 4)
                    extractedVersionCode = (major * 100 + minor * 10 + patch).toLong()
                }
            }

            // 3. Look for SHA256 checksum in body
            var sha256: String? = null
            val shaPattern = Pattern.compile("(?:sha-?256|checksum)\\s*[:=]?\\s*([a-fA-F0-9]{64})", Pattern.CASE_INSENSITIVE)
            val shaMatcher = shaPattern.matcher(body)
            if (shaMatcher.find()) {
                sha256 = shaMatcher.group(1)
            }

            ReleaseInfo(
                versionName = versionName,
                versionCode = if (extractedVersionCode > 0) extractedVersionCode else currentVersionCode + 1,
                tagName = tagName,
                name = name,
                body = body,
                publishedAt = publishedAt,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSize = apkSize,
                sha256 = sha256
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Downloads the APK directly inside FiveLight via HTTPS.
     * Prevents duplicate simultaneous downloads.
     */
    suspend fun downloadUpdate(releaseInfo: ReleaseInfo): UpdateState = withContext(Dispatchers.IO) {
        val currentState = _updateState.value
        if (currentState is UpdateState.Downloading) {
            return@withContext currentState
        }

        val updateDir = File(appContext.cacheDir, "updates").apply {
            if (!exists()) mkdirs()
        }
        val targetApk = File(updateDir, "fivelight_v${releaseInfo.versionName}_${releaseInfo.versionCode}.apk")

        if (targetApk.exists()) {
            targetApk.delete()
        }

        _updateState.value = UpdateState.Downloading(
            releaseInfo = releaseInfo,
            progressPercent = 0,
            bytesDownloaded = 0,
            totalBytes = releaseInfo.apkSize
        )

        val request = Request.Builder()
            .url(releaseInfo.apkDownloadUrl)
            .header("User-Agent", "FiveLight-Android-App/$currentVersionName")
            .get()
            .build()

        val call = httpClient.newCall(request)
        activeDownloadCall = call

        try {
            val response = call.execute()
            if (!response.isSuccessful) {
                targetApk.delete()
                val errMsg = when (response.code) {
                    404 -> "The update APK is temporarily unavailable on GitHub. Please try again in a few minutes."
                    in 500..599 -> "GitHub servers are temporarily unavailable. Please try again later."
                    else -> "Download failed (HTTP ${response.code})."
                }
                val errorState = UpdateState.Error(
                    message = errMsg,
                    isNetworkError = true,
                    canRetry = true,
                    failedReleaseInfo = releaseInfo
                )
                _updateState.value = errorState
                return@withContext errorState
            }

            val body = response.body
            if (body == null) {
                targetApk.delete()
                val errorState = UpdateState.Error(
                    message = "Download response was empty",
                    isNetworkError = true,
                    canRetry = true,
                    failedReleaseInfo = releaseInfo
                )
                _updateState.value = errorState
                return@withContext errorState
            }

            val totalBytes = if (body.contentLength() > 0) body.contentLength() else releaseInfo.apkSize
            var bytesDownloaded = 0L
            var lastEmittedPercent = -1
            var lastEmittedTime = 0L

            val inputStream: InputStream = body.byteStream()
            val outputStream = FileOutputStream(targetApk)

            val buffer = ByteArray(8192)
            var read: Int

            inputStream.use { input ->
                outputStream.use { output ->
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        bytesDownloaded += read

                        val percent = if (totalBytes > 0) ((bytesDownloaded * 100) / totalBytes).toInt() else 0
                        val now = System.currentTimeMillis()

                        // Throttle progress updates to avoid flooding Compose state
                        if (percent != lastEmittedPercent && (now - lastEmittedTime > 150 || percent == 100)) {
                            lastEmittedPercent = percent
                            lastEmittedTime = now
                            _updateState.value = UpdateState.Downloading(
                                releaseInfo = releaseInfo,
                                progressPercent = percent,
                                bytesDownloaded = bytesDownloaded,
                                totalBytes = totalBytes
                            )
                        }
                    }
                    output.flush()
                }
            }

            // Validate downloaded APK
            val validationResult = validateApk(targetApk, releaseInfo)
            if (validationResult.isSuccess) {
                val readyState = UpdateState.ReadyToInstall(
                    releaseInfo = releaseInfo,
                    apkFilePath = targetApk.absolutePath
                )
                _updateState.value = readyState
                readyState
            } else {
                targetApk.delete()
                val errorState = UpdateState.Error(
                    message = validationResult.exceptionOrNull()?.message ?: "Downloaded APK is invalid",
                    canRetry = true,
                    failedReleaseInfo = releaseInfo
                )
                _updateState.value = errorState
                errorState
            }
        } catch (e: Exception) {
            targetApk.delete()
            if (e is CancellationException) throw e
            val errorState = UpdateState.Error(
                message = "Download interrupted: ${e.localizedMessage ?: "Network error"}",
                isNetworkError = true,
                canRetry = true,
                failedReleaseInfo = releaseInfo
            )
            _updateState.value = errorState
            errorState
        } finally {
            activeDownloadCall = null
        }
    }

    fun cancelDownload() {
        pendingAutoInstallApkPath = null
        downloadJob?.cancel()
        downloadJob = null
        activeDownloadCall?.cancel()
        activeDownloadCall = null
        _updateState.value = UpdateState.Idle
    }

    /**
     * Validates the downloaded APK file:
     * - Existence and readability
     * - Application ID matching
     * - Version code comparison
     * - Signature compatibility
     * - Optional SHA-256 checksum verification
     */
    fun validateApk(apkFile: File, expectedRelease: ReleaseInfo): Result<Unit> {
        if (!apkFile.exists() || apkFile.length() <= 0) {
            return Result.failure(IllegalStateException("Downloaded APK file is empty or missing."))
        }

        // SHA-256 Checksum Verification
        if (!expectedRelease.sha256.isNullOrBlank()) {
            val computedSha256 = calculateSha256(apkFile)
            if (!computedSha256.equals(expectedRelease.sha256.trim(), ignoreCase = true)) {
                return Result.failure(IllegalStateException("APK SHA-256 checksum verification failed."))
            }
        }

        val pm = appContext.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_ACTIVITIES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES or PackageManager.GET_ACTIVITIES
        }

        val archiveInfo: PackageInfo? = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        if (archiveInfo == null) {
            return Result.failure(IllegalStateException("The downloaded file is not a valid Android APK."))
        }

        val archivePackageName = archiveInfo.packageName
        if (archivePackageName != appContext.packageName) {
            return Result.failure(
                IllegalStateException("Incompatible package ($archivePackageName). Expected ${appContext.packageName}.")
            )
        }

        val archiveVersionCode: Long = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }

        if (archiveVersionCode <= currentVersionCode) {
            return Result.failure(
                IllegalStateException("Downloaded APK version code ($archiveVersionCode) is not newer than installed ($currentVersionCode).")
            )
        }

        // Verify Android Signature Compatibility
        val signaturesMatch = verifySignatureCompatibility(pm, archiveInfo)
        if (!signaturesMatch) {
            return Result.failure(
                IllegalStateException("The downloaded update's signing certificate does not match the installed FiveLight app.")
            )
        }

        return Result.success(Unit)
    }

    private fun verifySignatureCompatibility(pm: PackageManager, archiveInfo: PackageInfo): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val installedInfo = pm.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val installedSigners = installedInfo.signingInfo?.apkContentsSigners
                val archiveSigners = archiveInfo.signingInfo?.apkContentsSigners

                if (installedSigners != null && archiveSigners != null && installedSigners.isNotEmpty() && archiveSigners.isNotEmpty()) {
                    val installedHashes = installedSigners.map { it.toByteArray().contentHashCode() }.toSet()
                    val archiveHashes = archiveSigners.map { it.toByteArray().contentHashCode() }.toSet()
                    installedHashes.intersect(archiveHashes).isNotEmpty()
                } else {
                    true
                }
            } else {
                @Suppress("DEPRECATION")
                val installedInfo = pm.getPackageInfo(appContext.packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                val installedSigs = installedInfo.signatures
                @Suppress("DEPRECATION")
                val archiveSigs = archiveInfo.signatures

                if (installedSigs != null && archiveSigs != null && installedSigs.isNotEmpty() && archiveSigs.isNotEmpty()) {
                    val installedHashes = installedSigs.map { it.toByteArray().contentHashCode() }.toSet()
                    val archiveHashes = archiveSigs.map { it.toByteArray().contentHashCode() }.toSet()
                    installedHashes.intersect(archiveHashes).isNotEmpty()
                } else {
                    true
                }
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Checks if the app has permission to install unknown apps (Android 8.0+).
     */
    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    /**
     * Returns an intent to navigate the user to Android's Install Unknown Apps settings page.
     */
    fun getInstallPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${appContext.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Launches the native Android package installer using FileProvider.
     */
    fun installUpdate(apkFilePath: String): Boolean {
        val apkFile = File(apkFilePath)
        if (!apkFile.exists()) {
            _updateState.value = UpdateState.Error("Update file not found on device.", canRetry = true)
            return false
        }

        return try {
            val apkUri: Uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            _updateState.value = UpdateState.Error(
                "Unable to launch package installer: ${e.localizedMessage ?: "Unknown error"}",
                canRetry = true
            )
            false
        }
    }

    fun resetState() {
        _updateState.value = UpdateState.Idle
    }
}
