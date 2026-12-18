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

package com.movtery.zalithlauncher.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File

private const val TAG = "ZynzStorage"
private const val PREFS = "zynz_storage"
private const val KEY_RESTARTS = "restart_attempts"
private const val MAX_RESTARTS = 2

/**
 * Semua data Zynz (instance dan versi, assets Minecraft, control, log) disimpan di /storage/emulated/0/.Zynz/.
 * Folder itu hanya bisa dibuat bila izin "akses semua file" sudah diberikan, sedangkan PathManager menentukan
 * foldernya SEKALI saat proses mulai. Karena itu:
 *  1. bila izin belum ada, pengguna diminta memberikannya (dialog + halaman pengaturan sistem);
 *  2. begitu izin ada tetapi folder yang terpakai masih yang lama, aplikasi dimulai ulang supaya PathManager
 *     memilih .Zynz (maksimal [MAX_RESTARTS] kali, agar tidak berputar bila folder tetap tidak bisa dibuat).
 */
object ZynzStorage {
    const val DIR_NAME = ".Zynz"

    @Volatile
    private var asked = false

    fun zynzDir(): File = File(Environment.getExternalStorageDirectory(), DIR_NAME)

    /** True bila PathManager memakai /storage/emulated/0/.Zynz sebagai folder data. */
    fun isUsingZynzDir(): Boolean = runCatching {
        PathManager.DIR_FILES_EXTERNAL.absolutePath.startsWith(zynzDir().absolutePath)
    }.getOrDefault(false)

    fun hasAllFilesAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else hasStoragePermissions(context)

    /** Dipanggil dari MainActivity setiap onCreate/onResume. */
    fun check(activity: Activity) {
        if (isUsingZynzDir()) {
            // Berhasil: nolkan hitungan restart supaya izin yang dicabut lalu diberikan lagi tetap bisa memulai ulang.
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_RESTARTS, 0).apply()
            return
        }

        if (hasAllFilesAccess(activity)) {
            restartForZynzDir(activity)
            return
        }

        if (asked) return
        asked = true
        checkStoragePermissions(
            activity = activity,
            title = R.string.zynz_storage_title,
            message = activity.getString(R.string.zynz_storage_message),
            messageSdk30 = activity.getString(R.string.zynz_storage_message),
        )
    }

    private fun restartForZynzDir(activity: Activity) {
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val attempts = prefs.getInt(KEY_RESTARTS, 0)
        if (attempts >= MAX_RESTARTS) {
            Logger.warning(TAG, "Folder ${zynzDir().absolutePath} tidak bisa dibuat walau izin ada; memakai folder lama.")
            return
        }
        prefs.edit().putInt(KEY_RESTARTS, attempts + 1).commit()
        val intent = activity.packageManager.getLaunchIntentForPackage(activity.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity.startActivity(intent)
        activity.finishAffinity()
        // Proses harus benar-benar berakhir: PathManager hanya memilih folder satu kali per proses.
        Runtime.getRuntime().exit(0)
    }
}
