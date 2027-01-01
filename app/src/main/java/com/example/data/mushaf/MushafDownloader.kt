package com.example.data.mushaf

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

sealed interface MushafDownloadState {
    data class Idle(
        val expectedBytes: Long = MushafDownloader.EXPECTED_ZIP_BYTES,
        val partialBytes: Long = 0L
    ) : MushafDownloadState

    data object CheckingStorage : MushafDownloadState

    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : MushafDownloadState

    data class Paused(
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : MushafDownloadState

    data class Extracting(
        val extractedEntries: Int,
        val totalEntries: Int
    ) : MushafDownloadState

    data class Error(
        val message: String,
        val partialBytes: Long = 0L,
        val totalBytes: Long = MushafDownloader.EXPECTED_ZIP_BYTES
    ) : MushafDownloadState

    data object Ready : MushafDownloadState
}

object MushafDownloader {
    const val DOWNLOAD_URL =
        "https://github.com/justtmehfoozz/five-light-apk/releases/download/mushaf-v1/mushaf-v1.zip"
    const val EXPECTED_ZIP_BYTES = 211_104_730L
    const val TOTAL_FONTS = 604
    const val TOTAL_ZIP_ENTRIES_ESTIMATE = 612
    const val RELEASE_TAG_TO_IGNORE = "mushaf-v1"

    private const val DIR_NAME = "mushaf_qpc_v2"
    private const val PART_ZIP_NAME = "mushaf-v1.zip.part"
    private const val UNZIPPED_ESTIMATE_BYTES = 280L * 1024L * 1024L
    private const val STORAGE_SAFETY_MARGIN_BYTES = 48L * 1024L * 1024L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val _state = MutableStateFlow<MushafDownloadState>(MushafDownloadState.Idle())
    val state: StateFlow<MushafDownloadState> = _state.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var pauseRequested = false

    fun getMushafDir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME)

    fun getPartZipFile(context: Context): File = File(getMushafDir(context), PART_ZIP_NAME)

    /**
     * Strictly verifies that all 604 page fonts, both SQLite databases, and the surah name
     * font are present and non-empty before allowing the reader to open.
     */
    fun isComplete(context: Context): Boolean {
        val dir = getMushafDir(context)
        if (!dir.exists()) return false

        val wordsDb = File(dir, "db/qpc-v2.db")
        val layoutDb = File(dir, "db/qpc-v2-15-lines.db")
        val surahFont = File(dir, "surah/surah-name-v4.ttf")
        if (!wordsDb.isNonEmptyFile() || !layoutDb.isNonEmptyFile() || !surahFont.isNonEmptyFile()) {
            return false
        }

        val fontsDir = File(dir, "fonts")
        if (!fontsDir.isDirectory) return false
        for (page in 1..TOTAL_FONTS) {
            if (!File(fontsDir, "p$page.ttf").isNonEmptyFile()) {
                return false
            }
        }
        return true
    }

    fun syncState(context: Context) {
        if (activeJob?.isActive == true) return
        if (isComplete(context)) {
            _state.value = MushafDownloadState.Ready
            return
        }
        val partial = getPartZipFile(context).takeIf { it.exists() }?.length() ?: 0L
        _state.value = if (partial > 0L) {
            MushafDownloadState.Paused(downloadedBytes = partial, totalBytes = EXPECTED_ZIP_BYTES)
        } else {
            MushafDownloadState.Idle(expectedBytes = EXPECTED_ZIP_BYTES, partialBytes = 0L)
        }
    }

    fun startOrResume(context: Context) {
        val appContext = context.applicationContext
        if (activeJob?.isActive == true) return
        if (isComplete(appContext)) {
            _state.value = MushafDownloadState.Ready
            return
        }

        pauseRequested = false
        activeJob = scope.launch {
            runDownloadAndExtract(appContext)
        }
    }

    fun pause(context: Context) {
        val appContext = context.applicationContext
        pauseRequested = true
        activeJob?.cancel()
        activeJob = null
        val partial = getPartZipFile(appContext).takeIf { it.exists() }?.length() ?: 0L
        _state.value = MushafDownloadState.Paused(
            downloadedBytes = partial,
            totalBytes = EXPECTED_ZIP_BYTES
        )
    }

    fun cancelAndClearPartial(context: Context) {
        val appContext = context.applicationContext
        pauseRequested = false
        activeJob?.cancel()
        activeJob = null
        runCatching {
            val part = getPartZipFile(appContext)
            if (part.exists()) part.delete()
        }
        _state.value = MushafDownloadState.Idle(
            expectedBytes = EXPECTED_ZIP_BYTES,
            partialBytes = 0L
        )
    }

    private suspend fun runDownloadAndExtract(context: Context) {
        val dir = getMushafDir(context)
        if (!dir.exists() && !dir.mkdirs()) {
            _state.value = MushafDownloadState.Error("Could not create storage directory.")
            return
        }

        val partFile = getPartZipFile(context)
        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        // Check available free storage before starting or resuming.
        _state.value = MushafDownloadState.CheckingStorage
        val remainingZipBytes = (EXPECTED_ZIP_BYTES - existingBytes).coerceAtLeast(0L)
        val requiredFreeBytes = remainingZipBytes + UNZIPPED_ESTIMATE_BYTES + STORAGE_SAFETY_MARGIN_BYTES
        val availableBytes = queryAvailableBytes(context)
        if (availableBytes < requiredFreeBytes) {
            val neededMb = (requiredFreeBytes + (1024L * 1024L - 1L)) / (1024L * 1024L)
            val freeMb = availableBytes / (1024L * 1024L)
            _state.value = MushafDownloadState.Error(
                message = "Not enough free storage. Need about ${neededMb} MB free (${freeMb} MB available).",
                partialBytes = existingBytes,
                totalBytes = EXPECTED_ZIP_BYTES
            )
            return
        }

        try {
            if (existingBytes < EXPECTED_ZIP_BYTES) {
                val requestBuilder = Request.Builder()
                    .url(DOWNLOAD_URL)
                    .header("User-Agent", "FiveLight-Android-App")
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val code = response.code
                    when {
                        code == 416 && existingBytes >= EXPECTED_ZIP_BYTES -> {
                            // Already fully downloaded; proceed to extraction.
                        }

                        !response.isSuccessful && code != 206 -> {
                            throw IllegalStateException("Download failed (HTTP $code). Please retry.")
                        }

                        else -> {
                            val isResume = (code == 206 && existingBytes > 0L)
                            if (!isResume) {
                                existingBytes = 0L
                            }
                            val body = response.body
                                ?: throw IllegalStateException("Empty download response.")
                            val contentLength = body.contentLength()
                            val totalBytes = when {
                                isResume && contentLength > 0L -> existingBytes + contentLength
                                !isResume && contentLength > 0L -> contentLength
                                else -> EXPECTED_ZIP_BYTES
                            }

                            var downloaded = existingBytes
                            var lastEmitMs = 0L
                            _state.value = MushafDownloadState.Downloading(downloaded, totalBytes)

                            val buffer = ByteArray(64 * 1024)
                            BufferedInputStream(body.byteStream(), buffer.size).use { input ->
                                FileOutputStream(partFile, isResume).use { output ->
                                    while (true) {
                                        if (!kotlinx.coroutines.currentCoroutineContext().isActive || pauseRequested) {
                                            throw CancellationException("Download paused")
                                        }
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        output.write(buffer, 0, read)
                                        downloaded += read
                                        val now = System.currentTimeMillis()
                                        if (now - lastEmitMs >= 100L || downloaded >= totalBytes) {
                                            lastEmitMs = now
                                            _state.value = MushafDownloadState.Downloading(downloaded, totalBytes)
                                        }
                                    }
                                    output.flush()
                                }
                            }
                        }
                    }
                }
            }

            if (pauseRequested) {
                throw CancellationException("Download paused")
            }

            extractZip(partFile, dir)

            if (!isComplete(context)) {
                throw IllegalStateException(
                    "Archive extracted, but required Mushaf files are missing. Please retry."
                )
            }

            // Delete zip only after successful extraction and completeness verification.
            if (partFile.exists()) {
                partFile.delete()
            }
            _state.value = MushafDownloadState.Ready
        } catch (_: CancellationException) {
            val saved = if (partFile.exists()) partFile.length() else 0L
            if (pauseRequested) {
                _state.value = MushafDownloadState.Paused(saved, EXPECTED_ZIP_BYTES)
            }
        } catch (e: Exception) {
            val saved = if (partFile.exists()) partFile.length() else 0L
            _state.value = MushafDownloadState.Error(
                message = e.message ?: "Download failed. Tap Retry to continue.",
                partialBytes = saved,
                totalBytes = EXPECTED_ZIP_BYTES
            )
        } finally {
            activeJob = null
        }
    }

    private suspend fun extractZip(zipFile: File, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath + File.separator
        val buffer = ByteArray(64 * 1024)
        var extracted = 0
        _state.value = MushafDownloadState.Extracting(0, TOTAL_ZIP_ENTRIES_ESTIMATE)

        ZipInputStream(BufferedInputStream(zipFile.inputStream(), buffer.size)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!kotlinx.coroutines.currentCoroutineContext().isActive || pauseRequested) {
                    throw CancellationException("Extraction cancelled")
                }
                val outFile = File(targetDir, entry.name)
                if (!outFile.canonicalPath.startsWith(canonicalTarget)) {
                    throw SecurityException("Blocked invalid zip entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.let { parent ->
                        if (!parent.exists()) parent.mkdirs()
                    }
                    val tmpFile = File(outFile.parentFile, "${outFile.name}.tmp")
                    BufferedOutputStream(FileOutputStream(tmpFile), buffer.size).use { bos ->
                        while (true) {
                            val read = zis.read(buffer)
                            if (read == -1) break
                            bos.write(buffer, 0, read)
                        }
                        bos.flush()
                    }
                    if (outFile.exists()) outFile.delete()
                    if (!tmpFile.renameTo(outFile)) {
                        tmpFile.delete()
                        throw IllegalStateException("Failed to write ${entry.name}")
                    }
                }
                zis.closeEntry()
                extracted++
                if (extracted % 12 == 0 || extracted >= TOTAL_ZIP_ENTRIES_ESTIMATE) {
                    _state.value = MushafDownloadState.Extracting(extracted, TOTAL_ZIP_ENTRIES_ESTIMATE)
                }
                entry = zis.nextEntry
            }
        }
    }

    private fun queryAvailableBytes(context: Context): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            Long.MAX_VALUE
        }
    }

    private fun File.isNonEmptyFile(): Boolean = exists() && isFile && length() > 0L

    fun formatMb(bytes: Long): String {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
