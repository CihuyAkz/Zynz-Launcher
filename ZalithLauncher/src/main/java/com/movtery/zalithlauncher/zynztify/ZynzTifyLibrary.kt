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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.zynztify

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val TAG = "ZynzTifyLibrary"

/**
 * Offline music library of ZynzTify. Songs are imported by the user (copied into
 * `<.Zynz>/ZynzTify/tracks`), the index lives in `<.Zynz>/ZynzTify/library.json`.
 * Nothing here touches the network.
 */
object ZynzTifyLibrary {
    private val gson = Gson()
    private val state = MutableStateFlow(ZynzTifyData())
    val data: StateFlow<ZynzTifyData> = state.asStateFlow()

    @Volatile private var loaded = false

    private val rootDir: File get() = File(PathManager.DIR_FILES_EXTERNAL, "ZynzTify").also { it.mkdirs() }
    val tracksDir: File get() = File(rootDir, "tracks").also { it.mkdirs() }
    private val indexFile: File get() = File(rootDir, "library.json")

    fun trackFile(track: ZynzTifyTrack): File = File(tracksDir, track.fileName)

    suspend fun ensureLoaded() {
        if (loaded) return
        withContext(Dispatchers.IO) {
            if (loaded) return@withContext
            runCatching {
                if (indexFile.exists()) {
                    gson.fromJson(indexFile.readText(), ZynzTifyData::class.java)?.let { parsed ->
                        // Drop entries whose audio file disappeared (e.g. the user cleaned the folder).
                        val valid = parsed.tracks.filter { trackFile(it).exists() }
                        val ids = valid.map { it.id }.toSet()
                        state.value = ZynzTifyData(
                            tracks = valid,
                            playlists = parsed.playlists.map { p -> p.copy(trackIds = p.trackIds.filter { it in ids }) },
                            favoriteIds = parsed.favoriteIds.filter { it in ids },
                        )
                    }
                }
            }.onFailure { Logger.warning(TAG, "Failed to read the library index", it) }
            loaded = true
        }
    }

    private suspend fun persist() = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(indexFile.parentFile, "library.json.tmp")
            tmp.writeText(gson.toJson(state.value))
            if (!tmp.renameTo(indexFile)) {
                indexFile.writeText(tmp.readText())
                tmp.delete()
            }
        }.onFailure { Logger.warning(TAG, "Failed to save the library index", it) }
    }

    /**
     * Copies the picked audio files into the library. Returns how many were added;
     * files that are already in the library (same name and size) are skipped.
     */
    suspend fun importUris(context: Context, uris: List<Uri>, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): Int {
        ensureLoaded()
        var added = 0
        uris.forEachIndexed { index, uri ->
            val track = withContext(Dispatchers.IO) { importOne(context, uri) }
            if (track != null) {
                state.update { it.copy(tracks = it.tracks + track) }
                added++
            }
            onProgress(index + 1, uris.size)
        }
        if (added > 0) persist()
        return added
    }

    private fun importOne(context: Context, uri: Uri): ZynzTifyTrack? = runCatching {
        val resolver = context.contentResolver
        var displayName = "track"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.let { displayName = it }
                size = if (c.isNull(1)) -1L else c.getLong(1)
            }
        }
        val ext = displayName.substringAfterLast('.', "").lowercase().takeIf { it.length in 1..5 } ?: "audio"
        val baseName = displayName.substringBeforeLast('.')

        // Skip duplicates: same original file name and byte size.
        val sourceKey = "$displayName|$size"
        if (size > 0 && state.value.tracks.any { it.sourceKey == sourceKey }) return@runCatching null

        val id = UUID.randomUUID().toString()
        val fileName = "$id.$ext"
        val target = File(tracksDir, fileName)
        resolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return@runCatching null

        var title = baseName
        var artist = ""
        var album = ""
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(target.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST).orEmpty()
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            // Not a decodable audio file: undo the copy.
            target.delete()
            return@runCatching null
        } finally {
            runCatching { retriever.release() }
        }

        ZynzTifyTrack(
            id = id, title = title, artist = artist, album = album,
            durationMs = duration, fileName = fileName, addedAt = System.currentTimeMillis(),
            sourceKey = sourceKey,
        )
    }.onFailure { Logger.warning(TAG, "Failed to import $uri", it) }.getOrNull()

    /** Embedded cover art (ID3 / MP4 / FLAC picture), or null if the file has none. */
    fun readCover(track: ZynzTifyTrack): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(trackFile(track).absolutePath)
            retriever.embeddedPicture
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun removeTrack(trackId: String) {
        val track = state.value.tracks.firstOrNull { it.id == trackId } ?: return
        state.update { d ->
            d.copy(
                tracks = d.tracks.filterNot { it.id == trackId },
                playlists = d.playlists.map { it.copy(trackIds = it.trackIds - trackId) },
                favoriteIds = d.favoriteIds - trackId,
            )
        }
        withContext(Dispatchers.IO) { trackFile(track).delete() }
        persist()
    }

    suspend fun toggleFavorite(trackId: String) {
        state.update { d ->
            d.copy(favoriteIds = if (trackId in d.favoriteIds) d.favoriteIds - trackId else d.favoriteIds + trackId)
        }
        persist()
    }

    suspend fun createPlaylist(name: String): String {
        val playlist = ZynzTifyPlaylist(id = UUID.randomUUID().toString(), name = name.trim())
        state.update { it.copy(playlists = it.playlists + playlist) }
        persist()
        return playlist.id
    }

    suspend fun renamePlaylist(playlistId: String, name: String) {
        state.update { d -> d.copy(playlists = d.playlists.map { if (it.id == playlistId) it.copy(name = name.trim()) else it }) }
        persist()
    }

    suspend fun deletePlaylist(playlistId: String) {
        state.update { d -> d.copy(playlists = d.playlists.filterNot { it.id == playlistId }) }
        persist()
    }

    suspend fun addToPlaylist(playlistId: String, trackId: String) {
        state.update { d ->
            d.copy(playlists = d.playlists.map {
                if (it.id == playlistId && trackId !in it.trackIds) it.copy(trackIds = it.trackIds + trackId) else it
            })
        }
        persist()
    }

    suspend fun removeFromPlaylist(playlistId: String, trackId: String) {
        state.update { d ->
            d.copy(playlists = d.playlists.map { if (it.id == playlistId) it.copy(trackIds = it.trackIds - trackId) else it })
        }
        persist()
    }
}
