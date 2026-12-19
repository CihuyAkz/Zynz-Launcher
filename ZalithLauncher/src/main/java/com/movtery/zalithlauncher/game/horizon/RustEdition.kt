/*
 * Zalith Launcher 2
 * Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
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

package com.movtery.zalithlauncher.game.horizon

import com.movtery.zalithlauncher.game.path.getVersionsHome
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionConfig
import com.movtery.zalithlauncher.game.version.installed.getZalithVersionPath
import java.io.File

/**
 * Instance Rust Edition (mesin Rust): diperlakukan seperti instalasi Java biasa. Dibuat lewat layar
 * "Create Installation", muncul di daftar versi, bisa dipilih/diganti nama/disalin/dihapus, dan dijalankan
 * dengan tombol PLAY. Bedanya hanya mesin yang dibuka: [HorizonEngine] (bukan JVM).
 *
 * Bentuk di disk (sama dengan instance Java, jadi VersionsManager mengenalinya tanpa perubahan):
 * ```
 * versions/<nama>/<nama>.json          JSON minimal (supaya dianggap versi yang valid)
 * versions/<nama>/<ZL>/version.config  isolasi aktif + ringkasan "Rust Edition"
 * versions/<nama>/<ZL>/engine          berisi "rust-edition": penanda jenis instance
 * versions/<nama>/edition-game/        folder game milik instance ini (dunia, resource pack, options.txt, dst.)
 * ```
 */
object RustEdition {
    /** Versi Minecraft yang dibawa mesinnya (Sunrise). Mesin ini hanya punya satu versi. */
    const val MINECRAFT_VERSION = "26.3"

    const val ENGINE_ID = "rust-edition"

    /** Nama subfolder game di dalam folder instance. */
    const val GAME_DIR_NAME = "edition-game"

    private const val MARKER_NAME = "engine"

    private fun markerFile(versionFolder: File) = File(getZalithVersionPath(versionFolder), MARKER_NAME)

    /** True bila folder versi ini adalah instance Rust Edition. */
    fun isEdition(versionFolder: File): Boolean =
        runCatching { markerFile(versionFolder).readText().trim() == ENGINE_ID }.getOrDefault(false)

    /**
     * Membuat instance Rust Edition baru bernama [name] di folder versions milik [gameHome].
     * Pemanggil sudah memeriksa nama (tidak kosong, nama berkas valid, belum dipakai).
     * @throws java.io.IOException bila folder atau berkas tidak bisa dibuat
     */
    fun create(gameHome: String, name: String): File {
        val folder = File(getVersionsHome(gameHome), name)
        if (!folder.isDirectory && !folder.mkdirs()) throw java.io.IOException("Cannot create $folder")

        File(folder, GAME_DIR_NAME).mkdirs()

        // JSON minimal: cukup agar parser versi menerimanya. Tidak ada library/aset karena tidak ada JVM.
        File(folder, "$name.json").writeText(
            """{"id":"$name","clientVersion":"$MINECRAFT_VERSION","type":"release",""" +
                """"mainClass":"rust.edition","libraries":[],""" +
                """"arguments":{"game":[],"jvm":[]}}"""
        )

        val config = VersionConfig.createIsolation(folder)
        config.versionSummary = "Rust Edition $MINECRAFT_VERSION"
        config.saveWithThrowable()

        val marker = markerFile(folder)
        marker.parentFile?.mkdirs()
        marker.writeText(ENGINE_ID)
        return folder
    }
}

/** True bila versi ini instance Rust Edition: PLAY membuka mesin Rust, bukan JVM. */
fun Version.isRustEdition(): Boolean = RustEdition.isEdition(getVersionPath())

/** Folder game instance Rust Edition ini (dunia, resource pack, options.txt, ...). */
fun Version.getEditionGameDir(): File = File(getVersionPath(), RustEdition.GAME_DIR_NAME)
