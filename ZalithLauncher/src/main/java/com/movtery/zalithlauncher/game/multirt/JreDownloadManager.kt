/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.game.multirt

import android.content.Context
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ZLApplication
import com.movtery.zalithlauncher.components.jre.Jre
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

private const val TAG = "JreDownloadManager"

/** Gagal mengunduh / memasang JRE. [message] sudah siap ditampilkan ke pengguna. */
class JreDownloadException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Mengunduh JRE internal (Java 8 / 17 / 21 / 25) sesuai kebutuhan, bukan dibundel di APK.
 *
 * Sumber: rilis `rolling` MojoLauncher/android-openjdk-build-multiarch. Tiap arsip
 * `jre{major}-pojav.zip` berisi `universal.tar.xz`, `bin-{arch}.tar.xz` dan `version`,
 * format yang sama dengan aset yang dulu dibundel, jadi dipasang lewat
 * [RuntimesManager.installRuntimeBinPack].
 */
object JreDownloadManager {
    private const val RELEASE_BASE =
        "https://github.com/MojoLauncher/android-openjdk-build-multiarch/releases/download/rolling"

    /** Arsip yang lebih kecil dari ini dianggap rusak / halaman error. */
    private const val MIN_ARCHIVE_BYTES = 5L * 1024 * 1024
    private const val PROGRESS_DOWNLOAD_SHARE = 0.9f

    private val locks = ConcurrentHashMap<String, Mutex>()

    fun archiveUrl(jre: Jre): String = "$RELEASE_BASE/jre${jre.majorVersion}-pojav.zip"

    /** @return true bila JRE internal ini sudah terpasang dan terbaca (punya versi). */
    fun isInstalled(jre: Jre): Boolean =
        RuntimesManager.isRuntimeExists(jre.jreName) &&
            RuntimesManager.forceReload(jre.jreName).versionString != null

    /**
     * Pastikan [jre] terpasang; unduh bila belum. Aman dipanggil bersamaan (satu unduhan per JRE).
     * @param onProgress progress 0..1 (-1 = tidak tentu) dan pesan siap tampil; dipanggil jarang (~400 ms)
     * @throws JreDownloadException bila gagal. [CancellationException] tetap diteruskan.
     */
    suspend fun ensureInstalled(
        context: Context,
        jre: Jre,
        onProgress: (progress: Float, message: String) -> Unit = { _, _ -> }
    ) {
        if (isInstalled(jre)) return
        val mutex = locks.getOrPut(jre.jreName) { Mutex() }
        mutex.withLock {
            if (isInstalled(jre)) return
            try {
                withContext(Dispatchers.IO) { download(context, jre, onProgress) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: JreDownloadException) {
                throw e
            } catch (e: Exception) {
                Logger.error(TAG, "Failed to install ${jre.jreName}", e)
                throw JreDownloadException(context.getString(R.string.jre_download_failed, jre.majorVersion), e)
            }
        }
    }

    private suspend fun download(
        context: Context,
        jre: Jre,
        onProgress: (Float, String) -> Unit
    ) {
        val major = jre.majorVersion
        val tempDir = File(context.cacheDir, "jre_downloads").apply { mkdirs() }
        val archive = File(tempDir, "jre$major-pojav.zip")
        try {
            onProgress(-1f, context.getString(R.string.jre_download_connecting, major))
            downloadFile(context, archiveUrl(jre), archive, major, onProgress)
            install(context, archive, jre, onProgress)
        } finally {
            archive.delete()
        }
    }

    private suspend fun downloadFile(
        context: Context,
        url: String,
        destination: File,
        major: Int,
        onProgress: (Float, String) -> Unit
    ) {
        require(url.startsWith("https://")) { "Only https downloads are allowed: $url" }
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 25_000
                readTimeout = 40_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ZynzLauncher (Android)")
            }
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                Logger.warning(TAG, "HTTP $status for $url")
                throw JreDownloadException(context.getString(R.string.jre_download_failed, major))
            }
            // Setelah redirect tetap wajib https
            if (connection.url.protocol != "https") {
                throw JreDownloadException(context.getString(R.string.jre_download_failed, major))
            }

            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastReport = 0L
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport >= 400) {
                            lastReport = now
                            val done = "%.1f".format(Locale.US, downloaded / MB)
                            if (total > 0) {
                                val fraction = (downloaded.toFloat() / total).coerceIn(0f, 1f)
                                onProgress(
                                    fraction * PROGRESS_DOWNLOAD_SHARE,
                                    context.getString(
                                        R.string.jre_download_downloading, major, done,
                                        "%.1f".format(Locale.US, total / MB)
                                    )
                                )
                            } else {
                                onProgress(-1f, context.getString(R.string.jre_download_downloading_unknown, major, done))
                            }
                        }
                    }
                }
            }
            if (destination.length() < MIN_ARCHIVE_BYTES || (total > 0 && destination.length() != total)) {
                Logger.warning(TAG, "Incomplete archive: ${destination.length()} / $total bytes")
                throw JreDownloadException(context.getString(R.string.jre_download_failed, major))
            }
        } catch (e: Exception) {
            destination.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun install(
        context: Context,
        archive: File,
        jre: Jre,
        onProgress: (Float, String) -> Unit
    ) {
        val major = jre.majorVersion
        val installing = context.getString(R.string.jre_download_installing, major)
        onProgress(PROGRESS_DOWNLOAD_SHARE, installing)

        val arch = Architecture.archAsString(ZLApplication.DEVICE_ARCHITECTURE)
        ZipFile(archive).use { zip ->
            val universal = zip.getEntry("universal.tar.xz")
            val bins = zip.getEntry("bin-$arch.tar.xz")
            if (universal == null || bins == null) {
                Logger.warning(TAG, "Archive has no universal/bin-$arch entry for ${jre.jreName}")
                throw JreDownloadException(context.getString(R.string.jre_download_failed, major))
            }
            val version = zip.getEntry("version")
                ?.let { entry -> zip.getInputStream(entry).bufferedReader().use { it.readText() }.trim() }
                ?.takeIf { it.isNotEmpty() }
                ?: major.toString()

            zip.getInputStream(universal).use { universalStream ->
                zip.getInputStream(bins).use { binStream ->
                    RuntimesManager.installRuntimeBinPack(
                        universalFileInputStream = universalStream,
                        platformBinsInputStream = binStream,
                        name = jre.jreName,
                        binPackVersion = version,
                        updateProgress = { _, _ -> onProgress(0.95f, installing) }
                    )
                }
            }
        }
        RuntimesManager.postPrepare(jre.jreName)

        // Validasi: harus terbaca dan versi mayornya cocok dengan yang diminta
        val runtime = RuntimesManager.forceReload(jre.jreName)
        if (runtime.versionString == null || runtime.javaVersion != major) {
            Logger.error(TAG, "Installed ${jre.jreName} failed validation: ${runtime.versionString}")
            RuntimesManager.removeRuntime(jre.jreName)
            throw JreDownloadException(context.getString(R.string.jre_download_failed, major))
        }
        onProgress(1f, context.getString(R.string.jre_download_ready, major))
    }

    private const val MB = 1024f * 1024f
}
