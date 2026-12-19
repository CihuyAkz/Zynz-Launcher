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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.keepalive.TaskKeepAlive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The game runs in its own process (`:game`) while [ZynzTifyPlayer] lives in the launcher process.
 * This bridge connects them with package-restricted broadcasts:
 *  - game process  -> launcher process: playback commands ([Command])
 *  - launcher process -> game process: now-playing state ([ZynzTifyRemoteState])
 */
object ZynzTifyBridge {
    const val ACTION_COMMAND = "com.movtery.zalithlauncher.zynztify.COMMAND"
    const val ACTION_STATE = "com.movtery.zalithlauncher.zynztify.STATE"

    const val EXTRA_COMMAND = "command"
    const val EXTRA_SEEK_MS = "seek_ms"

    const val EXTRA_HAS_TRACK = "has_track"
    const val EXTRA_TRACK_ID = "track_id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_ARTIST = "artist"
    const val EXTRA_PLAYING = "playing"
    const val EXTRA_POSITION_MS = "position_ms"
    const val EXTRA_DURATION_MS = "duration_ms"

    enum class Command { PLAY_PAUSE, NEXT, PREVIOUS, SEEK, REQUEST_STATE }
}

/** Now-playing snapshot as seen from the game process. */
data class ZynzTifyRemoteState(
    val hasTrack: Boolean = false,
    val trackId: String? = null,
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    /** [android.os.SystemClock.elapsedRealtime] when this snapshot arrived, to interpolate the position. */
    val receivedAt: Long = 0L,
)

/**
 * Launcher-process side. Started once from `MainActivity` (the process that owns the player).
 */
object ZynzTifyBridgeHost {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false
    private var keepAliveHeld = false
    private var releaseJob: Job? = null
    private lateinit var appContext: Context

    /** After this long without playing, the keep-alive foreground service is released. */
    private const val PAUSED_KEEP_ALIVE_MS = 120_000L

    fun ensureStarted(context: Context) {
        if (started) return
        started = true
        appContext = context.applicationContext

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.getStringExtra(ZynzTifyBridge.EXTRA_COMMAND)
                    ?.let { runCatching { ZynzTifyBridge.Command.valueOf(it) }.getOrNull() }) {
                    ZynzTifyBridge.Command.PLAY_PAUSE -> ZynzTifyPlayer.togglePlayPause()
                    ZynzTifyBridge.Command.NEXT -> ZynzTifyPlayer.next()
                    ZynzTifyBridge.Command.PREVIOUS -> ZynzTifyPlayer.previous()
                    ZynzTifyBridge.Command.SEEK ->
                        ZynzTifyPlayer.seekTo(intent.getLongExtra(ZynzTifyBridge.EXTRA_SEEK_MS, 0L))
                    ZynzTifyBridge.Command.REQUEST_STATE -> publish(ZynzTifyPlayer.state.value)
                    null -> Unit
                }
            }
        }
        ContextCompat.registerReceiver(
            appContext, receiver, IntentFilter(ZynzTifyBridge.ACTION_COMMAND),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        scope.launch {
            ZynzTifyLibrary.ensureLoaded()
            var last: ZynzTifyPlayerState? = null
            ZynzTifyPlayer.state.collect { s ->
                updateKeepAlive(s)
                val prev = last
                last = s
                //position ticks arrive every ~400 ms; the overlay only needs about one per second
                val changed = prev == null ||
                    prev.currentTrackId != s.currentTrackId ||
                    prev.isPlaying != s.isPlaying ||
                    prev.durationMs != s.durationMs ||
                    prev.positionMs / 1000L != s.positionMs / 1000L
                if (changed) publish(s)
            }
        }
    }

    /** Keeps the launcher process alive while music plays behind the game. */
    private fun updateKeepAlive(s: ZynzTifyPlayerState) {
        if (s.isPlaying) {
            releaseJob?.cancel()
            releaseJob = null
            if (!keepAliveHeld) {
                keepAliveHeld = true
                TaskKeepAlive.acquire()
            }
        } else if (keepAliveHeld && releaseJob == null) {
            releaseJob = scope.launch {
                delay(PAUSED_KEEP_ALIVE_MS)
                if (keepAliveHeld) {
                    keepAliveHeld = false
                    TaskKeepAlive.release()
                }
                releaseJob = null
            }
        }
    }

    private fun publish(s: ZynzTifyPlayerState) {
        val track = s.currentTrackId?.let { id -> ZynzTifyLibrary.data.value.tracks.firstOrNull { it.id == id } }
        val intent = Intent(ZynzTifyBridge.ACTION_STATE)
            .setPackage(appContext.packageName)
            .putExtra(ZynzTifyBridge.EXTRA_HAS_TRACK, s.currentTrackId != null)
            .putExtra(ZynzTifyBridge.EXTRA_TRACK_ID, s.currentTrackId)
            .putExtra(ZynzTifyBridge.EXTRA_TITLE, track?.title.orEmpty())
            .putExtra(ZynzTifyBridge.EXTRA_ARTIST, track?.artist.orEmpty())
            .putExtra(ZynzTifyBridge.EXTRA_PLAYING, s.isPlaying)
            .putExtra(ZynzTifyBridge.EXTRA_POSITION_MS, s.positionMs)
            .putExtra(ZynzTifyBridge.EXTRA_DURATION_MS, s.durationMs)
        appContext.sendBroadcast(intent)
    }
}

/**
 * Game-process side: mirrors the player state and sends commands to the launcher process.
 */
object ZynzTifyRemote {
    private val _state = MutableStateFlow(ZynzTifyRemoteState())
    val state: StateFlow<ZynzTifyRemoteState> = _state.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            _state.value = ZynzTifyRemoteState(
                hasTrack = intent.getBooleanExtra(ZynzTifyBridge.EXTRA_HAS_TRACK, false),
                trackId = intent.getStringExtra(ZynzTifyBridge.EXTRA_TRACK_ID),
                title = intent.getStringExtra(ZynzTifyBridge.EXTRA_TITLE).orEmpty(),
                artist = intent.getStringExtra(ZynzTifyBridge.EXTRA_ARTIST).orEmpty(),
                isPlaying = intent.getBooleanExtra(ZynzTifyBridge.EXTRA_PLAYING, false),
                positionMs = intent.getLongExtra(ZynzTifyBridge.EXTRA_POSITION_MS, 0L),
                durationMs = intent.getLongExtra(ZynzTifyBridge.EXTRA_DURATION_MS, 0L),
                receivedAt = android.os.SystemClock.elapsedRealtime(),
            )
        }
    }

    fun register(context: Context) {
        ContextCompat.registerReceiver(
            context.applicationContext, receiver, IntentFilter(ZynzTifyBridge.ACTION_STATE),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        send(context, ZynzTifyBridge.Command.REQUEST_STATE)
    }

    fun unregister(context: Context) {
        runCatching { context.applicationContext.unregisterReceiver(receiver) }
    }

    fun send(context: Context, command: ZynzTifyBridge.Command, seekMs: Long = 0L) {
        context.applicationContext.sendBroadcast(
            Intent(ZynzTifyBridge.ACTION_COMMAND)
                .setPackage(context.packageName)
                .putExtra(ZynzTifyBridge.EXTRA_COMMAND, command.name)
                .putExtra(ZynzTifyBridge.EXTRA_SEEK_MS, seekMs)
        )
    }
}
