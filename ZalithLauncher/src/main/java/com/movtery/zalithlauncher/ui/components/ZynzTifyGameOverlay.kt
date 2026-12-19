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

package com.movtery.zalithlauncher.ui.components

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.zynztify.ZynzTifyBridge
import com.movtery.zalithlauncher.zynztify.ZynzTifyRemote
import kotlinx.coroutines.delay

private val OverlayBg = Color(0xE6181818)
private val OverlayGreen = Color(0xFF1DB954)
private val OverlayText = Color(0xFFFFFFFF)
private val OverlaySubtext = Color(0xFFB3B3B3)

private const val PREFS = "zynz_overlay"
private const val KEY_HIDDEN = "hidden"
private const val TOAST_MS = 4_000L

/**
 * In-game ZynzTify overlay (runs in the `:game` process):
 *  - a Spotify-style "now playing" toast whenever the song changes;
 *  - a small handle that opens a mini controller (previous / play-pause / next / seek);
 *  - the controller can be hidden down to a nearly invisible dot; the choice is remembered.
 * Everywhere else the overlay does not consume touches, so it never gets in the way of the game.
 */
@Composable
fun ZynzTifyGameOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        ZynzTifyRemote.register(context)
        onDispose { ZynzTifyRemote.unregister(context) }
    }

    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val remote by ZynzTifyRemote.state.collectAsStateWithLifecycle()
    var hidden by remember { mutableStateOf(prefs.getBoolean(KEY_HIDDEN, false)) }
    var expanded by remember { mutableStateOf(false) }
    var toastVisible by remember { mutableStateOf(false) }

    //Toast saat lagu berganti / mulai diputar
    LaunchedEffect(remote.trackId, remote.isPlaying) {
        if (remote.hasTrack && remote.isPlaying && !hidden) {
            toastVisible = true
            delay(TOAST_MS)
            toastVisible = false
        }
    }

    //Posisi lagu diinterpolasi secara lokal di antara siaran dari proses launcher
    var progress by remember { mutableFloatStateOf(0f) }
    var positionMs by remember { mutableStateOf(0L) }
    val visibleUi = remote.hasTrack && (expanded || toastVisible)
    LaunchedEffect(remote, visibleUi) {
        if (!visibleUi) return@LaunchedEffect
        while (true) {
            val now = if (remote.isPlaying) SystemClock.elapsedRealtime() - remote.receivedAt else 0L
            val pos = (remote.positionMs + now).coerceIn(0L, remote.durationMs.coerceAtLeast(1L))
            positionMs = pos
            progress = if (remote.durationMs > 0) pos.toFloat() / remote.durationMs else 0f
            if (!remote.isPlaying) break
            delay(500)
        }
    }

    if (!remote.hasTrack) return

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            //Panel pengontrol
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
            ) {
                MiniController(
                    title = remote.title,
                    artist = remote.artist,
                    isPlaying = remote.isPlaying,
                    progress = progress,
                    durationMs = remote.durationMs,
                    onSeek = { f ->
                        ZynzTifyRemote.send(context, ZynzTifyBridge.Command.SEEK, (f * remote.durationMs).toLong())
                    },
                    onPrevious = { ZynzTifyRemote.send(context, ZynzTifyBridge.Command.PREVIOUS) },
                    onPlayPause = { ZynzTifyRemote.send(context, ZynzTifyBridge.Command.PLAY_PAUSE) },
                    onNext = { ZynzTifyRemote.send(context, ZynzTifyBridge.Command.NEXT) },
                    onCollapse = { expanded = false },
                    onHide = {
                        expanded = false
                        hidden = true
                        prefs.edit().putBoolean(KEY_HIDDEN, true).apply()
                    },
                )
            }

            //Toast "sedang diputar"
            AnimatedVisibility(
                visible = toastVisible && !expanded && !hidden,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
            ) {
                NowPlayingToast(
                    title = remote.title,
                    artist = remote.artist,
                    progress = progress,
                    onOpen = { toastVisible = false; expanded = true },
                    onDismiss = { toastVisible = false },
                )
            }

            //Pegangan kecil; saat disembunyikan hanya tersisa titik samar
            if (!expanded) {
                if (hidden) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(OverlayGreen.copy(alpha = 0.25f))
                            .clickable {
                                hidden = false
                                prefs.edit().putBoolean(KEY_HIDDEN, false).apply()
                                expanded = true
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(OverlayBg.copy(alpha = 0.55f))
                            .clickable { expanded = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_music_note), null,
                            tint = OverlayGreen, modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingToast(
    title: String,
    artist: String,
    progress: Float,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(260.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(OverlayBg)
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(R.drawable.ic_music_note), null, tint = OverlayGreen, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title.ifBlank { stringResource(R.string.zynztify_overlay_unknown_title) },
                    color = OverlayText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (artist.isNotBlank()) {
                    Text(artist, color = OverlaySubtext, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(
                painterResource(R.drawable.ic_close), stringResource(R.string.zynztify_overlay_dismiss),
                tint = OverlaySubtext,
                modifier = Modifier.size(18.dp).clickable(onClick = onDismiss),
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = OverlayGreen,
            trackColor = Color(0x33FFFFFF),
        )
    }
}

@Composable
private fun MiniController(
    title: String,
    artist: String,
    isPlaying: Boolean,
    progress: Float,
    durationMs: Long,
    onSeek: (Float) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onCollapse: () -> Unit,
    onHide: () -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .width(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(OverlayBg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title.ifBlank { stringResource(R.string.zynztify_overlay_unknown_title) },
                    color = OverlayText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (artist.isNotBlank()) {
                    Text(artist, color = OverlaySubtext, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(
                painterResource(R.drawable.ic_visibility_off_outlined), stringResource(R.string.zynztify_overlay_hide),
                tint = OverlaySubtext,
                modifier = Modifier.size(20.dp).clickable(onClick = onHide),
            )
            Icon(
                painterResource(R.drawable.ic_close), stringResource(R.string.zynztify_overlay_close),
                tint = OverlaySubtext,
                modifier = Modifier.size(20.dp).clickable(onClick = onCollapse),
            )
        }

        Slider(
            value = if (dragging) dragValue else progress,
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = { dragging = false; onSeek(dragValue) },
            enabled = durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = OverlayText,
                activeTrackColor = OverlayGreen,
                inactiveTrackColor = Color(0x33FFFFFF),
            ),
            modifier = Modifier.fillMaxWidth().height(24.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_skip_previous_filled), stringResource(R.string.zynztify_previous),
                tint = OverlayText, modifier = Modifier.size(28.dp).clickable(onClick = onPrevious),
            )
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(OverlayText).clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (isPlaying) R.drawable.ic_pause_filled else R.drawable.ic_play_arrow_filled),
                    null, tint = Color.Black, modifier = Modifier.size(22.dp),
                )
            }
            Icon(
                painterResource(R.drawable.ic_skip_next_filled), stringResource(R.string.zynztify_next),
                tint = OverlayText, modifier = Modifier.size(28.dp).clickable(onClick = onNext),
            )
        }
    }
}
