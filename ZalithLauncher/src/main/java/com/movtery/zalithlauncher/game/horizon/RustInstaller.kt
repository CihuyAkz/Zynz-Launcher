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

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File

/**
 * Instalasi file game Rust Edition yang dijalankan Zynz, seperti instalasi Java: unduh file resmi Minecraft,
 * pasang runtime Java sementara, ekstrak, lalu siapkan menjadi resource yang dibaca mesin. Tidak ada layar
 * penyiapan Starling di dalam game.
 *
 * Pekerjaannya dijalankan oleh mesin sendiri (kode Rust `zynz_install.rs`) di prosesnya (`:rust`), tanpa jendela
 * game: [install] membuka `ZynzInstallActivity` yang transparan, lalu membaca `files/starling/install-status.json`
 * dan menampilkannya lewat [onProgress]. Resource-nya dipakai bersama semua instance Rust Edition, jadi hanya
 * instance pertama yang perlu menunggu; berikutnya langsung selesai ([isPrepared]).
 */
object RustInstaller {
    const val ACTIVITY_CLASS = "io.github.juanluci.starling.ZynzInstallActivity"

    /** Harus sama dengan `zynz_install::STATUS` dan `zynz_install::CANCEL` di mesin. */
    private const val STATUS_FILE = "install-status.json"
    private const val CANCEL_FILE = "install-cancel"

    private const val POLL_MS = 400L
    /** Batas menunggu status pertama dari mesin (proses :rust dan pustakanya perlu dimuat dulu). */
    private const val START_TIMEOUT_MS = 45_000L
    /** Mesin menulis status tiap 0,5 detik; selama ini tidak ada yang baru berarti prosesnya sudah mati. */
    private const val STALE_MS = 90_000L
    /** Batas menunggu proses mesin berakhir setelah pemasangan selesai. */
    private const val EXIT_WAIT_MS = 10_000L

    enum class Phase { Check, Download, Java, Unpack, Prepare, Cleanup, Done, Failed, Cancelled }

    /** @param done bita terunduh (Download/Java), @param total bita seluruhnya, 0 bila tidak diketahui. */
    data class Status(val phase: Phase, val done: Long = 0, val total: Long = 0, val message: String = "")

    sealed interface Result {
        data object Success : Result
        data object Cancelled : Result
        /** [reason] id string bila bukan dari mesin, selain itu [message] dari mesin. */
        data class Failure(val message: String?, @androidx.annotation.StringRes val reason: Int? = null) : Result
    }

    private fun homeDir(context: Context) = HorizonEngine.engineHome(context)
    private fun resourcesDir(context: Context) = File(homeDir(context), "resources")

    /** True bila resource yang dibaca mesin sudah lengkap (sama dengan `zynz_install::prepared`). */
    fun isPrepared(context: Context): Boolean {
        val resources = resourcesDir(context)
        return File(resources, "sunrise-resources.json").isFile &&
            File(resources, "assets/minecraft/sounds.json").isFile
    }

    /** True bila proses mesin (`:rust`) sedang berjalan: game atau pemasang lain. */
    fun isEngineRunning(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val name = "${context.packageName}:rust"
        return manager.runningAppProcesses?.any { it.processName == name } == true
    }

    private fun readStatus(file: File): Pair<Status, Long>? = runCatching {
        val json = JSONObject(file.readText())
        val phase = when (json.optString("phase")) {
            "check" -> Phase.Check
            "download" -> Phase.Download
            "java" -> Phase.Java
            "unpack" -> Phase.Unpack
            "prepare" -> Phase.Prepare
            "cleanup" -> Phase.Cleanup
            "done" -> Phase.Done
            "failed" -> Phase.Failed
            "cancelled" -> Phase.Cancelled
            else -> return@runCatching null
        }
        Status(phase, json.optLong("done"), json.optLong("total"), json.optString("message")) to json.optLong("updated")
    }.getOrNull()

    /**
     * Memasang file game bila belum ada. Berhenti bila coroutine-nya dibatalkan (mesin diminta berhenti).
     * [onProgress] dipanggil di thread pemanggil.
     */
    suspend fun install(context: Context, onProgress: (Status) -> Unit): Result {
        val availability = HorizonEngine.availability(context)
        if (availability is HorizonEngine.Availability.Unavailable) {
            return Result.Failure(null, availability.reason)
        }
        if (isPrepared(context)) return Result.Success
        if (isEngineRunning(context)) {
            return Result.Failure(null, com.movtery.zalithlauncher.R.string.zynz_rust_install_err_running)
        }

        val home = homeDir(context)
        val statusFile = File(home, STATUS_FILE)
        val cancelFile = File(home, CANCEL_FILE)
        var finished = false
        try {
            withContext(Dispatchers.IO) {
                home.mkdirs()
                statusFile.delete()
                cancelFile.delete()
            }
            onProgress(Status(Phase.Check))
            val startedAt = System.currentTimeMillis()
            try {
                context.startActivity(
                    Intent()
                        .setClassName(context.packageName, ACTIVITY_CLASS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION),
                    ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
                )
            } catch (e: Exception) {
                return Result.Failure(e.message ?: e.javaClass.simpleName)
            }

            var seen = false
            while (true) {
                delay(POLL_MS)
                val read = withContext(Dispatchers.IO) { readStatus(statusFile) }
                val now = System.currentTimeMillis()
                if (read == null) {
                    if (!seen && now - startedAt > START_TIMEOUT_MS) {
                        return Result.Failure(null, com.movtery.zalithlauncher.R.string.zynz_rust_install_err_start)
                    }
                    continue
                }
                seen = true
                val (status, updated) = read
                onProgress(status)
                when (status.phase) {
                    Phase.Done -> {
                        finished = true
                        // Proses mesin berakhir sendiri beberapa detik setelah selesai; PLAY yang membuka mesin
                        // lagi di proses yang sama akan ditolak, jadi tunggu sampai prosesnya benar-benar hilang.
                        withTimeoutOrNull(EXIT_WAIT_MS) {
                            while (isEngineRunning(context)) delay(200)
                        }
                        return Result.Success
                    }
                    Phase.Failed -> {
                        finished = true
                        return Result.Failure(status.message.ifBlank { null })
                    }
                    Phase.Cancelled -> {
                        finished = true
                        return Result.Cancelled
                    }
                    else -> {
                        // Mesin menulis ulang status tiap tick: yang basi berarti prosesnya mati di tengah jalan.
                        if (updated > 0 && now - updated > STALE_MS && !isEngineRunning(context)) {
                            finished = true
                            return Result.Failure(null, com.movtery.zalithlauncher.R.string.zynz_rust_install_err_died)
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            if (!finished) {
                // Dibatalkan (dialog ditutup): minta mesin berhenti; unduhan yang sudah ada dilanjutkan lain kali.
                runCatching { cancelFile.writeText("1") }
            }
        }
    }
}
