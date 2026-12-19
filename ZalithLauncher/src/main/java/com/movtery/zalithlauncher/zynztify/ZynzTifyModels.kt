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

/** A song imported by the user into ZynzTify. The audio file is a private copy inside the library folder. */
data class ZynzTifyTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    /** File name inside the ZynzTify `tracks` folder. */
    val fileName: String,
    val addedAt: Long,
    /** "original file name|size in bytes" of the imported file, used to skip duplicate imports. */
    val sourceKey: String = "",
)

data class ZynzTifyPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
)

/** Everything ZynzTify persists in `library.json`. */
data class ZynzTifyData(
    val tracks: List<ZynzTifyTrack> = emptyList(),
    val playlists: List<ZynzTifyPlaylist> = emptyList(),
    val favoriteIds: List<String> = emptyList(),
)
