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

package com.movtery.zalithlauncher.ui.screens.content.zynz

import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import com.movtery.zalithlauncher.zynztify.ZynzTifyLibrary
import com.movtery.zalithlauncher.zynztify.ZynzTifyPlayer
import com.movtery.zalithlauncher.zynztify.ZynzTifyPlaylist
import com.movtery.zalithlauncher.zynztify.ZynzTifyRepeat
import com.movtery.zalithlauncher.zynztify.ZynzTifyTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SpBackground = Color(0xFF121212)
private val SpRail = Color(0xFF0A0A0C)
private val SpCard = Color(0xFF1C1C21)
private val SpSelected = Color(0xFF2A2A31)
private val SpGreen = Color(0xFF1ED760)
private val SpText = Color(0xFFFFFFFF)
private val SpSubtext = Color(0xFFB3B3B3)

/** What the center pane is currently showing. */
private sealed interface Section {
    data object Songs : Section
    data object Liked : Section
    data class Playlist(val id: String) : Section
}

/**
 * ZynzTify: built-in offline music player. Users import their own audio files; nothing is streamed.
 * Layout: library rail on the left, song list in the middle, Spotify-style player bar at the bottom.
 */
@Composable
fun ZynzTifyScreen(backScreenViewModel: ScreenBackStackViewModel) {
    BaseScreen(
        screenKey = NormalNavKey.ZynzTify,
        currentKey = backScreenViewModel.mainScreen.currentKey
    ) { _ ->
        ZynzTifyContent()
    }
}

@Composable
private fun ZynzTifyContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val library by ZynzTifyLibrary.data.collectAsStateWithLifecycle()
    val player by ZynzTifyPlayer.state.collectAsStateWithLifecycle()

    var section by remember { mutableStateOf<Section>(Section.Songs) }
    var query by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renamePlaylist by remember { mutableStateOf<ZynzTifyPlaylist?>(null) }
    var deletePlaylist by remember { mutableStateOf<ZynzTifyPlaylist?>(null) }
    var deleteTrack by remember { mutableStateOf<ZynzTifyTrack?>(null) }

    LaunchedEffect(Unit) { ZynzTifyLibrary.ensureLoaded() }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            importing = 0 to uris.size
            val added = ZynzTifyLibrary.importUris(context, uris) { done, total -> importing = done to total }
            importing = null
            val msg = if (added > 0) context.getString(R.string.zynztify_import_done, added)
            else context.getString(R.string.zynztify_import_none)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
    val pickAudio = { importLauncher.launch(arrayOf("audio/*", "application/ogg")) }

    // If the selected playlist was deleted, fall back to Songs.
    val activeSection = (section as? Section.Playlist)
        ?.takeIf { s -> library.playlists.none { it.id == s.id } }
        ?.let { Section.Songs } ?: section

    val byId = remember(library.tracks) { library.tracks.associateBy { it.id } }
    val sectionTracks = when (val s = activeSection) {
        Section.Songs -> library.tracks.sortedBy { it.title.lowercase() }
        Section.Liked -> library.favoriteIds.mapNotNull { byId[it] }
        is Section.Playlist -> library.playlists.firstOrNull { it.id == s.id }?.trackIds?.mapNotNull { byId[it] }.orEmpty()
    }
    val visibleTracks = remember(sectionTracks, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) sectionTracks
        else sectionTracks.filter { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q) }
    }
    val currentTrack = player.currentTrackId?.let { byId[it] }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SpBackground)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LibraryRail(
                modifier = Modifier.width(190.dp).fillMaxHeight(),
                section = activeSection,
                songCount = library.tracks.size,
                likedCount = library.favoriteIds.size,
                playlists = library.playlists,
                onSelect = { section = it; query = "" },
                onCreatePlaylist = { showCreatePlaylist = true },
                onRenamePlaylist = { renamePlaylist = it },
                onDeletePlaylist = { deletePlaylist = it },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F2A22), SpBackground), endY = 420f))
            ) {
                val title = when (val s = activeSection) {
                    Section.Songs -> stringResource(R.string.zynztify_songs)
                    Section.Liked -> stringResource(R.string.zynztify_liked)
                    is Section.Playlist -> library.playlists.firstOrNull { it.id == s.id }?.name.orEmpty()
                }
                SectionHeader(
                    title = title,
                    count = sectionTracks.size,
                    query = query,
                    onQueryChange = { query = it },
                    importing = importing,
                    onImport = pickAudio,
                    onPlayAll = {
                        if (visibleTracks.isNotEmpty()) ZynzTifyPlayer.playQueue(context, visibleTracks, 0)
                    },
                )

                if (visibleTracks.isEmpty()) {
                    EmptyState(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        section = activeSection,
                        searching = query.isNotBlank(),
                        query = query,
                        onImport = pickAudio,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        itemsIndexed(visibleTracks, key = { _, t -> t.id }) { index, track ->
                            TrackRow(
                                index = index + 1,
                                track = track,
                                isCurrent = track.id == player.currentTrackId,
                                isPlaying = track.id == player.currentTrackId && player.isPlaying,
                                isFavorite = track.id in library.favoriteIds,
                                playlists = library.playlists,
                                inPlaylist = (activeSection as? Section.Playlist)?.id,
                                onPlay = { ZynzTifyPlayer.playQueue(context, visibleTracks, index) },
                                onToggleFavorite = { scope.launch { ZynzTifyLibrary.toggleFavorite(track.id) } },
                                onAddToPlaylist = { pid -> scope.launch { ZynzTifyLibrary.addToPlaylist(pid, track.id) } },
                                onRemoveFromPlaylist = { pid -> scope.launch { ZynzTifyLibrary.removeFromPlaylist(pid, track.id) } },
                                onDelete = { deleteTrack = track },
                            )
                        }
                    }
                }
            }
        }

        PlayerBar(
            track = currentTrack,
            isFavorite = currentTrack?.id in library.favoriteIds,
            isPlaying = player.isPlaying,
            positionMs = player.positionMs,
            durationMs = player.durationMs.takeIf { it > 0 } ?: (currentTrack?.durationMs ?: 0L),
            shuffle = player.shuffle,
            repeat = player.repeat,
            onToggleFavorite = { currentTrack?.let { t -> scope.launch { ZynzTifyLibrary.toggleFavorite(t.id) } } },
        )
    }

    if (showCreatePlaylist) {
        NameDialog(
            title = stringResource(R.string.zynztify_new_playlist),
            confirmText = stringResource(R.string.zynztify_create),
            initial = "",
            onDismiss = { showCreatePlaylist = false },
            onConfirm = { name ->
                showCreatePlaylist = false
                scope.launch { section = Section.Playlist(ZynzTifyLibrary.createPlaylist(name)) }
            },
        )
    }
    renamePlaylist?.let { p ->
        NameDialog(
            title = stringResource(R.string.zynztify_rename),
            confirmText = stringResource(R.string.zynztify_save),
            initial = p.name,
            onDismiss = { renamePlaylist = null },
            onConfirm = { name -> renamePlaylist = null; scope.launch { ZynzTifyLibrary.renamePlaylist(p.id, name) } },
        )
    }
    deletePlaylist?.let { p ->
        AlertDialog(
            onDismissRequest = { deletePlaylist = null },
            title = { Text(stringResource(R.string.zynztify_delete_playlist_title)) },
            text = { Text(stringResource(R.string.zynztify_delete_playlist_desc, p.name)) },
            confirmButton = {
                TextButton(onClick = { deletePlaylist = null; scope.launch { ZynzTifyLibrary.deletePlaylist(p.id) } }) {
                    Text(stringResource(R.string.zynztify_delete))
                }
            },
            dismissButton = { TextButton(onClick = { deletePlaylist = null }) { Text(stringResource(R.string.zynztify_cancel)) } },
        )
    }
    deleteTrack?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTrack = null },
            title = { Text(stringResource(R.string.zynztify_remove_song_title)) },
            text = { Text(stringResource(R.string.zynztify_remove_song_desc, t.title)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteTrack = null
                    ZynzTifyPlayer.stopIfPlaying(t.id)
                    scope.launch { ZynzTifyLibrary.removeTrack(t.id) }
                }) { Text(stringResource(R.string.zynztify_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteTrack = null }) { Text(stringResource(R.string.zynztify_cancel)) } },
        )
    }
}

@Composable
private fun LibraryRail(
    section: Section,
    songCount: Int,
    likedCount: Int,
    playlists: List<ZynzTifyPlaylist>,
    onSelect: (Section) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRenamePlaylist: (ZynzTifyPlaylist) -> Unit,
    onDeletePlaylist: (ZynzTifyPlaylist) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(SpRail).padding(10.dp)) {
        Text(
            stringResource(R.string.zynztify_title),
            color = SpGreen, fontFamily = ZynzButtonFont, fontSize = 20.sp,
            modifier = Modifier.padding(start = 6.dp, top = 2.dp),
        )
        Text(
            stringResource(R.string.zynztify_tagline),
            color = SpSubtext, fontSize = 10.sp,
            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
        )
        RailItem(stringResource(R.string.zynztify_songs), songCount, section == Section.Songs, onClick = { onSelect(Section.Songs) })
        RailItem(stringResource(R.string.zynztify_liked), likedCount, section == Section.Liked, onClick = { onSelect(Section.Liked) })

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.zynztify_playlists),
                color = SpSubtext, fontSize = 11.sp, modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).clickable(onClick = onCreatePlaylist),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.zynztify_new_playlist),
                    tint = SpSubtext, modifier = Modifier.size(18.dp),
                )
            }
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(playlists, key = { _, p -> p.id }) { _, p ->
                var menu by remember { mutableStateOf(false) }
                Box {
                    RailItem(
                        label = p.name, count = p.trackIds.size,
                        selected = (section as? Section.Playlist)?.id == p.id,
                        onClick = { onSelect(Section.Playlist(p.id)) },
                        onLongClick = { menu = true },
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.zynztify_rename)) },
                            onClick = { menu = false; onRenamePlaylist(p) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.zynztify_delete)) },
                            onClick = { menu = false; onDeletePlaylist(p) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RailItem(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) SpSelected else Color.Transparent)
            .then(
                if (onLongClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                else Modifier.clickable(onClick = onClick)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label, color = if (selected) SpText else SpSubtext, fontSize = 13.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Text("$count", color = SpSubtext, fontSize = 10.sp)
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    importing: Pair<Int, Int>?,
    onImport: () -> Unit,
    onPlayAll: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = SpText, fontFamily = ZynzButtonFont, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(pluralStringResource(R.plurals.zynztify_song_count, count, count), color = SpSubtext, fontSize = 11.sp)
        }

        // Search field
        val searchShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier.width(210.dp).height(34.dp).clip(searchShape).background(SpCard).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, tint = SpSubtext, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.zynztify_search_hint), color = SpSubtext, fontSize = 11.sp, maxLines = 1)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = SpText, fontSize = 12.sp),
                    cursorBrush = SolidColor(SpGreen),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    painterResource(R.drawable.ic_close), null, tint = SpSubtext,
                    modifier = Modifier.size(14.dp).clickable { onQueryChange("") },
                )
            }
        }

        // Play all
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(SpGreen).clickable(onClick = onPlayAll),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_play_arrow_filled),
                contentDescription = stringResource(R.string.zynztify_play),
                tint = Color.Black, modifier = Modifier.size(24.dp),
            )
        }

        // Import
        val importShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(importShape)
                .background(SpSelected)
                .clickable(enabled = importing == null, onClick = onImport)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (importing == null) {
                Icon(painterResource(R.drawable.ic_add), null, tint = SpText, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.zynztify_import), color = SpText, fontSize = 12.sp, maxLines = 1)
            } else {
                Text(stringResource(R.string.zynztify_importing, importing.first, importing.second), color = SpGreen, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun EmptyState(
    section: Section,
    searching: Boolean,
    query: String,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(R.drawable.ic_music_note), null, tint = SpSubtext, modifier = Modifier.size(40.dp))
        Spacer8()
        when {
            searching -> Text(stringResource(R.string.zynztify_no_results, query), color = SpSubtext, fontSize = 13.sp)
            section == Section.Songs -> {
                Text(stringResource(R.string.zynztify_empty_title), color = SpText, fontFamily = ZynzButtonFont, fontSize = 16.sp)
                Spacer8()
                Text(stringResource(R.string.zynztify_empty_desc), color = SpSubtext, fontSize = 12.sp)
                Spacer8()
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(SpGreen).clickable(onClick = onImport)
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(stringResource(R.string.zynztify_import), color = Color.Black, fontSize = 13.sp)
                }
            }
            section == Section.Liked -> Text(stringResource(R.string.zynztify_empty_liked), color = SpSubtext, fontSize = 13.sp)
            else -> Text(stringResource(R.string.zynztify_empty_playlist), color = SpSubtext, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Spacer8() = Box(Modifier.size(8.dp))

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRow(
    index: Int,
    track: ZynzTifyTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playlists: List<ZynzTifyPlaylist>,
    inPlaylist: String?,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isCurrent) SpSelected else Color.Transparent)
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.Center) {
            if (isPlaying) {
                Icon(painterResource(R.drawable.ic_pause_filled), null, tint = SpGreen, modifier = Modifier.size(16.dp))
            } else {
                Text("$index", color = if (isCurrent) SpGreen else SpSubtext, fontSize = 12.sp)
            }
        }
        TrackCover(track, 38.dp)
        Column(modifier = Modifier.weight(1.4f)) {
            Text(track.title, color = if (isCurrent) SpGreen else SpText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                track.artist.ifBlank { stringResource(R.string.zynztify_unknown_artist) },
                color = SpSubtext, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            track.album, color = SpSubtext, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painterResource(if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_outlined),
            contentDescription = stringResource(if (isFavorite) R.string.zynztify_unlike else R.string.zynztify_like),
            tint = if (isFavorite) SpGreen else SpSubtext,
            modifier = Modifier.size(18.dp).clickable(onClick = onToggleFavorite),
        )
        Text(formatTime(track.durationMs), color = SpSubtext, fontSize = 11.sp, modifier = Modifier.width(36.dp))
        Box {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.zynztify_more),
                tint = SpSubtext,
                modifier = Modifier.size(20.dp).clickable { menu = true },
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.zynztify_play)) }, onClick = { menu = false; onPlay() })
                DropdownMenuItem(
                    text = { Text(stringResource(if (isFavorite) R.string.zynztify_unlike else R.string.zynztify_like)) },
                    onClick = { menu = false; onToggleFavorite() },
                )
                if (playlists.isNotEmpty()) {
                    Text(
                        stringResource(R.string.zynztify_add_to_playlist),
                        color = SpSubtext, fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                    playlists.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            enabled = track.id !in p.trackIds,
                            onClick = { menu = false; onAddToPlaylist(p.id) },
                        )
                    }
                }
                if (inPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.zynztify_remove_from_playlist)) },
                        onClick = { menu = false; onRemoveFromPlaylist(inPlaylist) },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.zynztify_remove_song)) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun PlayerBar(
    track: ZynzTifyTrack?,
    isFavorite: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffle: Boolean,
    repeat: ZynzTifyRepeat,
    onToggleFavorite: () -> Unit,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val enabled = track != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .background(Color(0xFF000000))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Now playing (left)
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TrackCover(track, 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track?.title ?: stringResource(R.string.zynztify_nothing_playing),
                    color = SpText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (track != null) {
                    Text(
                        track.artist.ifBlank { stringResource(R.string.zynztify_unknown_artist) },
                        color = SpSubtext, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (track != null) {
                Icon(
                    painterResource(if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_outlined),
                    contentDescription = null,
                    tint = if (isFavorite) SpGreen else SpSubtext,
                    modifier = Modifier.size(20.dp).clickable(onClick = onToggleFavorite),
                )
            }
        }

        // Controls + seek bar (center)
        Column(
            modifier = Modifier.weight(1.6f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ControlIcon(R.drawable.ic_shuffle, R.string.zynztify_shuffle, if (shuffle) SpGreen else SpSubtext, enabled) { ZynzTifyPlayer.toggleShuffle() }
                ControlIcon(R.drawable.ic_skip_previous_filled, R.string.zynztify_previous, SpText, enabled) { ZynzTifyPlayer.previous() }
                Box(
                    modifier = Modifier
                        .size(34.dp).clip(CircleShape).background(if (enabled) SpText else SpSelected)
                        .clickable(enabled = enabled) { ZynzTifyPlayer.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(if (isPlaying) R.drawable.ic_pause_filled else R.drawable.ic_play_arrow_filled),
                        contentDescription = stringResource(if (isPlaying) R.string.zynztify_pause else R.string.zynztify_play),
                        tint = Color.Black, modifier = Modifier.size(22.dp),
                    )
                }
                ControlIcon(R.drawable.ic_skip_next_filled, R.string.zynztify_next, SpText, enabled) { ZynzTifyPlayer.next() }
                ControlIcon(
                    if (repeat == ZynzTifyRepeat.ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
                    R.string.zynztify_repeat,
                    if (repeat == ZynzTifyRepeat.OFF) SpSubtext else SpGreen,
                    enabled,
                ) { ZynzTifyPlayer.cycleRepeat() }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                val shown = dragging ?: fraction
                Text(formatTime((shown * durationMs).toLong()), color = SpSubtext, fontSize = 10.sp, modifier = Modifier.width(34.dp))
                Slider(
                    value = shown,
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { ZynzTifyPlayer.seekTo((it * durationMs).toLong()) }
                        dragging = null
                    },
                    enabled = enabled && durationMs > 0,
                    modifier = Modifier.weight(1f).height(20.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = SpText,
                        activeTrackColor = SpGreen,
                        inactiveTrackColor = SpSelected,
                        disabledThumbColor = SpSelected,
                        disabledActiveTrackColor = SpSelected,
                        disabledInactiveTrackColor = SpSelected,
                    ),
                )
                Text(formatTime(durationMs), color = SpSubtext, fontSize = 10.sp, modifier = Modifier.width(34.dp))
            }
        }

        Box(modifier = Modifier.weight(0.4f))
    }
}

@Composable
private fun ControlIcon(iconRes: Int, descRes: Int, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    Icon(
        painterResource(iconRes),
        contentDescription = stringResource(descRes),
        tint = if (enabled) tint else SpSelected,
        modifier = Modifier.size(22.dp).clickable(enabled = enabled, onClick = onClick),
    )
}

private object NoCover

private val coverCache = LruCache<String, Any>(48)

/** Embedded cover art if the file has one, otherwise a green-tinted note placeholder. */
@Composable
private fun TrackCover(track: ZynzTifyTrack?, size: Dp) {
    val bitmap by produceState<ImageBitmap?>(null, track?.id) {
        if (track == null) { value = null; return@produceState }
        val cached = coverCache.get(track.id)
        if (cached != null) {
            value = cached as? ImageBitmap
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            ZynzTifyLibrary.readCover(track)?.let { bytes ->
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > 256) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }
        coverCache.put(track.id, decoded ?: NoCover)
        value = decoded
    }
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2E5A3B), Color(0xFF1B2B22)))),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                painterResource(R.drawable.ic_music_note), null,
                tint = SpGreen, modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    confirmText: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                singleLine = true,
                label = { Text(stringResource(R.string.zynztify_playlist_name)) },
            )
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name) }) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.zynztify_cancel)) } },
    )
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
