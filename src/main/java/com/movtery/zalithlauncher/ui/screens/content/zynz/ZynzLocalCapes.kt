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

package com.movtery.zalithlauncher.ui.screens.content.zynz

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.path.PathManager
import org.apache.commons.io.FileUtils
import java.io.File
import java.security.MessageDigest

/**
 * Galeri jubah LOKAL. File PNG disimpan di folder launcher pada perangkat ini dan
 * dipasang ke akun sebagai override lokal ([Account.getLocalCapeFile]).
 * Tidak ada yang diunggah ke Microsoft maupun server autentikasi.
 */
object LocalCapeStore {
    class InvalidCapeException : Exception("Cape must be a PNG with a 2:1 ratio, e.g. 64x32")

    private fun galleryDir(): File =
        File(PathManager.DIR_ACCOUNT_CAPE, "local_gallery").apply { mkdirs() }

    /** Daftar jubah di galeri, terbaru dulu. */
    fun list(): List<File> =
        galleryDir().listFiles { f -> f.isFile && f.extension.equals("png", true) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    /** Nama tampilan: buang awalan timestamp dan ekstensi. */
    fun displayName(file: File): String =
        file.nameWithoutExtension.substringAfter('_', file.nameWithoutExtension).ifBlank { file.nameWithoutExtension }

    fun sha256(file: File): String? = runCatching {
        MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
    }.getOrNull()

    /** Jubah galeri yang sedang dipasang di [account] (dibandingkan lewat isi file). */
    fun activeIn(account: Account, gallery: List<File>): File? {
        val active = account.getLocalCapeFile().takeIf { it.exists() }?.let { sha256(it) } ?: return null
        return gallery.firstOrNull { sha256(it) == active }
    }

    /** Impor PNG dari [uri] ke galeri. Melempar [InvalidCapeException] bila ukuran tidak sesuai. */
    fun import(context: Context, uri: Uri): File {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw InvalidCapeException()
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        val w = opts.outWidth
        val h = opts.outHeight
        if (w < 64 || w % 64 != 0 || w != h * 2) throw InvalidCapeException()

        val original = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        val clean = (original ?: "cape").substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9 .-]"), "").trim().take(24).ifBlank { "cape" }
        val target = File(galleryDir(), "${System.currentTimeMillis()}_$clean.png")
        target.writeBytes(bytes)
        return target
    }

    /** Pasang [file] sebagai override lokal [account]; null = hapus override. */
    fun apply(account: Account, file: File?) {
        val target = account.getLocalCapeFile()
        if (file == null) FileUtils.deleteQuietly(target) else file.copyTo(target, overwrite = true)
    }

    fun delete(account: Account, file: File) {
        if (activeIn(account, listOf(file)) != null) FileUtils.deleteQuietly(account.getLocalCapeFile())
        FileUtils.deleteQuietly(file)
    }
}
