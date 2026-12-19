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

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.isLocalAccount
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

/** API mesin Rust Rust Edition. */
enum class RustApi(val id: String) {
    /** Mesin Horizon asli: belum tersedia (Coming Soon). */
    HORIZON("horizon"),

    /** Sunrise: Minecraft Java 26.3 yang ditulis ulang dalam Rust (mesin Rust Edition). */
    SUNRISE("sunrise"),
}

/**
 * Mesin Rust "Rust Edition" (Sunrise). Tidak ada JVM, client.jar, atau mod Fabric/Forge.
 *
 * - Pustaka `libsunrise_android.so` dan kelas Java `io.github.juanluci.starling.GameActivity` (proses `:rust`)
 *   dibangun dari sumber oleh CI (docs/rust-engine.md) dan dipasang ke APK saat build oleh
 *   scripts/fetch-horizon-engine.sh. Tanpa itu, [availability] mengembalikan [Availability.Unavailable].
 * - Folder data privat mesin: `files/starling` (GameActivity mengarahkan getFilesDir() ke sana). Folder gamenya
 *   (dunia, resource pack, dan berkas Minecraft) ada di `/storage/emulated/0/.Zynz/horizon` bila izin
 *   "akses semua file" sudah diberikan, selain itu di folder privat.
 * - Akun offline yang dipilih di launcher diteruskan lewat `accounts/accounts.json` milik mesin. Akun Microsoft
 *   masuk lewat layar akun mesin sendiri.
 * - Berkas resmi Minecraft (sekitar 500 MiB) diunduh dan disiapkan oleh layar milik mesin pada peluncuran pertama.
 */
object HorizonEngine {
    /** Nama kelas WAJIB persis ini: fungsi JNI di pustaka mesin terikat pada nama paket dan kelasnya. */
    const val ACTIVITY_CLASS = "io.github.juanluci.starling.GameActivity"

    /** Nama extra Intent untuk folder game instance; HARUS sama dengan StarlingActivity.EXTRA_GAME_DIR. */
    const val EXTRA_GAME_DIR = "zynz_game_dir"

    const val LIBRARY_FILE = "libsunrise_android.so"

    /** Nama subfolder data privat mesin (harus sama dengan GameActivity.subfolder pada patch zynz1/0001). */
    const val HOME_DIR = "starling"

    private const val MIN_SDK = 26

    sealed interface Availability {
        data object Ready : Availability
        data class Unavailable(@StringRes val reason: Int) : Availability
    }

    /** True bila pustaka mesin ikut terpasang di APK ini (cukup memeriksa satu berkas). */
    fun isBundled(context: Context): Boolean =
        File(context.applicationInfo.nativeLibraryDir, LIBRARY_FILE).isFile

    fun availability(context: Context): Availability {
        if (Build.VERSION.SDK_INT < MIN_SDK) return Availability.Unavailable(R.string.zynz_rust_err_sdk)
        if (!android.os.Process.is64Bit() || "arm64-v8a" !in Build.SUPPORTED_64_BIT_ABIS) {
            return Availability.Unavailable(R.string.zynz_rust_err_abi)
        }
        if (!isBundled(context)) return Availability.Unavailable(R.string.zynz_rust_err_missing)
        return Availability.Ready
    }

    /** Folder data privat mesin: sama dengan getFilesDir() milik GameActivity di proses `:rust`. */
    internal fun engineHome(context: Context): File = File(context.filesDir, HOME_DIR)

    /** Nama pemain offline yang diterima mesin: 1 sampai 16 huruf, angka, atau garis bawah. */
    fun validOfflineName(name: String): Boolean =
        name.length in 1..16 && name.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' }

    /**
     * Membuka mesin Sunrise. [account] (bila ada) dipakai untuk akun offline; akun lain masuk lewat layar mesin.
     * [gameDir] (bila ada) adalah folder game instance: dunia, resource pack, dan options.txt disimpan di sana,
     * jadi tiap instance Rust Edition punya isinya sendiri. Tanpa itu mesin memakai folder bersama `.Zynz/horizon`.
     * false bila ditolak (alasannya sudah ditampilkan), true bila peluncuran dimulai.
     */
    fun launch(context: Context, account: Account?, gameDir: File? = null): Boolean {
        val status = availability(context)
        if (status is Availability.Unavailable) {
            Toast.makeText(context, status.reason, Toast.LENGTH_LONG).show()
            return false
        }
        return try {
            val offlineName = account?.takeIf { it.isLocalAccount() }?.username
            if (offlineName != null && !validOfflineName(offlineName)) {
                Toast.makeText(context, R.string.zynz_rust_err_name, Toast.LENGTH_LONG).show()
            }
            writeAccountsFile(context, offlineName?.takeIf { validOfflineName(it) })
            context.startActivity(
                Intent()
                    .setClassName(context.packageName, ACTIVITY_CLASS)
                    // REORDER_TO_FRONT: bila mesin masih berjalan di latar, kembali ke sana, bukan membuka yang kedua.
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    // Dibaca StarlingActivity.sharedFolder (patch Zynz): folder game milik instance ini.
                    .also { intent -> gameDir?.let { intent.putExtra(EXTRA_GAME_DIR, it.absolutePath) } },
                // Tanpa animasi peralihan: layar mesin muncul seketika begitu siap.
                ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
            )
            true
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.zynz_rust_err_launch, e.message ?: e.javaClass.simpleName), Toast.LENGTH_LONG).show()
            false
        }
    }

    /**
     * accounts/accounts.json milik mesin (format Starling: accounts, selected, offline, offline_selected): memilih
     * [offlineName] sebagai pemain, atau tidak memilih siapa pun (null) agar mesin memakai akunnya sendiri. Akun yang
     * sudah ada (mis. dibuat di dalam mesin) dipertahankan; hanya pilihan pemain yang diubah.
     */
    private fun writeAccountsFile(context: Context, offlineName: String?) {
        val folder = File(engineHome(context), "accounts")
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Folder akun mesin tidak bisa dibuat")
        val file = File(folder, "accounts.json")
        val json = try {
            JSONObject(file.readText())
        } catch (_: Exception) {
            JSONObject()
        }
        val offline = json.optJSONArray("offline") ?: JSONArray()
        if (offlineName != null && (0 until offline.length()).none { offline.optString(it) == offlineName }) {
            offline.put(offlineName)
        }
        if (!json.has("accounts")) json.put("accounts", JSONArray())
        json.put("offline", offline)
        // Pilihan akun Microsoft ("selected") hanya diubah mesin; di sini hanya pemain offline yang dipilih.
        if (offlineName != null) {
            json.put("selected", JSONObject.NULL)
            json.put("offline_selected", offlineName)
        }
        val temp = File(folder, "accounts.json.tmp")
        temp.writeText(json.toString())
        temp.setReadable(false, false)
        temp.setReadable(true, true)
        file.delete()
        if (!temp.renameTo(file)) {
            temp.delete()
            throw IOException("accounts.json tidak bisa disimpan")
        }
    }
}
