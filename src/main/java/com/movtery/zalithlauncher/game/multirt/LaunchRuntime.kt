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
import com.movtery.zalithlauncher.components.jre.Jre
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.GameSettings

/**
 * Memastikan Java yang dibutuhkan saat launch sudah ada. JRE internal tidak lagi dibundel,
 * jadi bila belum terpasang akan diunduh. Keputusannya meniru `GameLauncher.getRuntime()`.
 */
object LaunchRuntime {
    /** JRE internal terkecil yang majornya >= [required] (maksimal Java 25). */
    fun jreForJavaVersion(required: Int): Jre =
        Jre.entries.sortedBy { it.majorVersion }.firstOrNull { it.majorVersion >= required } ?: Jre.JRE_25

    /**
     * @param manifestJavaMajor `javaVersion.majorVersion` dari manifest game (null = anggap Java 8)
     * @param onProgress progress 0..1 (-1 = tidak tentu) dan pesan siap tampil
     */
    suspend fun ensureForLaunch(
        context: Context,
        version: Version,
        manifestJavaMajor: Int?,
        onProgress: (progress: Float, message: String) -> Unit = { _, _ -> }
    ) {
        val versionRuntime = version.getJavaRuntime()
        var runtime = versionRuntime.ifEmpty { GameSettings.javaRuntime.getValue() }

        if (RuntimesManager.isRuntimeExists(runtime)) {
            // Pilihan eksplisit per-versi yang ada dipakai apa adanya
            if (versionRuntime.isNotEmpty()) return
        } else {
            // Sama seperti GameLauncher: lingkungan hilang -> kembali ke Internal-8
            runtime = Jre.JRE_8.jreName
        }

        if (!GameSettings.autoPickJavaRuntime.getValue()) {
            // Tanpa auto-pick, runtime terpilih sendiri yang harus ada
            if (!RuntimesManager.isRuntimeExists(runtime)) {
                Jre.entries.firstOrNull { it.jreName == runtime }
                    ?.let { JreDownloadManager.ensureInstalled(context, it, onProgress) }
            }
            return
        }

        val loader = version.getVersionInfo()?.primaryLoader?.loader
        val target = when (loader) {
            ModLoader.BABRIC -> 17
            else -> manifestJavaMajor ?: 8
        }

        val picked = RuntimesManager.forceReload(runtime)
        if (picked.javaVersion != 0 && picked.javaVersion >= target) return
        // Sudah ada runtime lain (termasuk impor pengguna) yang memenuhi kebutuhan
        if (RuntimesManager.getNearestJreName(target) != null) return

        JreDownloadManager.ensureInstalled(context, jreForJavaVersion(target), onProgress)
    }
}
