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
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "ZynzTifyPlayer"

enum class ZynzTifyRepeat { OFF, ALL, ONE }

data class ZynzTifyPlayerState(
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: ZynzTifyRepeat = ZynzTifyRepeat.OFF,
)

/**
 * Process-wide player so the music keeps going while the user moves between launcher screens.
 * Must be used from the main thread.
 */
object ZynzTifyPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(ZynzTifyPlayerState())
    val state: StateFlow<ZynzTifyPlayerState> = _state.asStateFlow()

    private var player: ExoPlayer? = null
    private var ticker: Job? = null

    private fun obtain(context: Context): ExoPlayer {
        player?.let { return it }
        val exo = ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startTicker() else stopTicker()
                syncPosition()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _state.update { it.copy(currentTrackId = mediaItem?.mediaId, positionMs = 0L) }
                syncPosition()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) syncPosition()
                if (playbackState == Player.STATE_ENDED) {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Logger.warning(TAG, "Playback error, skipping to the next song", error)
                exo.takeIf { it.hasNextMediaItem() }?.let {
                    it.seekToNextMediaItem()
                    it.prepare()
                    it.play()
                }
            }
        })
        player = exo
        return exo
    }

    private fun syncPosition() {
        val exo = player ?: return
        val duration = exo.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: _state.value.durationMs
        _state.update { it.copy(positionMs = exo.currentPosition.coerceAtLeast(0L), durationMs = duration) }
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                syncPosition()
                delay(400)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun mediaItemOf(track: ZynzTifyTrack): MediaItem =
        MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(android.net.Uri.fromFile(ZynzTifyLibrary.trackFile(track)))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist.ifBlank { null })
                    .setAlbumTitle(track.album.ifBlank { null })
                    .build()
            )
            .build()

    /** Replaces the queue with [queue] and starts playing [startIndex]. */
    fun playQueue(context: Context, queue: List<ZynzTifyTrack>, startIndex: Int) {
        if (queue.isEmpty()) return
        val exo = obtain(context)
        exo.setMediaItems(queue.map(::mediaItemOf), startIndex.coerceIn(0, queue.lastIndex), 0L)
        exo.prepare()
        exo.play()
        _state.update { it.copy(currentTrackId = queue[startIndex.coerceIn(0, queue.lastIndex)].id, durationMs = queue[startIndex.coerceIn(0, queue.lastIndex)].durationMs, positionMs = 0L) }
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.playbackState == Player.STATE_ENDED) {
            exo.seekTo(0, 0L)
            exo.play()
        } else if (exo.isPlaying) exo.pause() else exo.play()
    }

    fun next() {
        val exo = player ?: return
        if (exo.hasNextMediaItem()) exo.seekToNextMediaItem() else if (exo.repeatMode == Player.REPEAT_MODE_ALL) exo.seekTo(0, 0L)
        exo.play()
    }

    /** Like Spotify: after 3 seconds, "previous" restarts the current song first. */
    fun previous() {
        val exo = player ?: return
        if (exo.currentPosition > 3000L || !exo.hasPreviousMediaItem()) exo.seekTo(0L) else exo.seekToPreviousMediaItem()
        exo.play()
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs.coerceAtLeast(0L))
        syncPosition()
    }

    fun toggleShuffle() {
        val exo = player ?: return
        exo.shuffleModeEnabled = !exo.shuffleModeEnabled
        _state.update { it.copy(shuffle = exo.shuffleModeEnabled) }
    }

    fun cycleRepeat() {
        val exo = player ?: return
        val next = when (_state.value.repeat) {
            ZynzTifyRepeat.OFF -> ZynzTifyRepeat.ALL
            ZynzTifyRepeat.ALL -> ZynzTifyRepeat.ONE
            ZynzTifyRepeat.ONE -> ZynzTifyRepeat.OFF
        }
        exo.repeatMode = when (next) {
            ZynzTifyRepeat.OFF -> Player.REPEAT_MODE_OFF
            ZynzTifyRepeat.ALL -> Player.REPEAT_MODE_ALL
            ZynzTifyRepeat.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeat = next) }
    }

    /** Called when a song is deleted from the library so it cannot keep playing. */
    fun stopIfPlaying(trackId: String) {
        if (_state.value.currentTrackId == trackId) stop()
    }

    fun pause() {
        player?.pause()
    }

    fun stop() {
        stopTicker()
        player?.run {
            stop()
            clearMediaItems()
        }
        _state.value = ZynzTifyPlayerState(shuffle = _state.value.shuffle, repeat = _state.value.repeat)
    }

    fun release() {
        stopTicker()
        player?.release()
        player = null
        _state.value = ZynzTifyPlayerState()
    }
}
