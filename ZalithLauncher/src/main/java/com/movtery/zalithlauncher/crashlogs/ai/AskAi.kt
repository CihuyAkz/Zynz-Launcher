/*
 * Zynz Launcher
 * Fitur "Tanya AI" pada layar crash.
 *
 * Tanpa API key dan tanpa layanan yang tidak bisa diakses publik: launcher hanya menyiapkan
 * prompt berisi info crash + potongan log, menyalinnya ke clipboard, lalu membuka aplikasi
 * AI (kalau terpasang) atau versi web-nya. Pengguna tinggal menempel/mengirim.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.crashlogs.ai

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.net.toUri
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.utils.copyText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile

/**
 * Layanan AI yang bisa dibuka dari layar crash.
 * @param packageName paket aplikasi resminya di Android
 * @param webUrl alamat versi web, dipakai jika aplikasinya tidak terpasang
 */
enum class AiProvider(
    val title: String,
    val packageName: String,
    val webUrl: String
) {
    CHATGPT("ChatGPT", "com.openai.chatgpt", "https://chatgpt.com/"),
    GEMINI("Gemini", "com.google.android.apps.bard", "https://gemini.google.com/app"),
    CLAUDE("Claude", "com.anthropic.claude", "https://claude.ai/new")
}

private const val AI_COPY_LABEL = "Zynz crash prompt"
private const val MAX_LOG_CHARS = 6000
private const val TAIL_BYTES = 32L * 1024

/**
 * Membaca bagian akhir file log (bagian yang paling relevan saat crash).
 * Dibaca dari belakang agar log berukuran besar tidak membebani memori.
 */
private fun readLogTail(file: File): String {
    if (!file.exists() || !file.isFile) return ""
    return runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val start = (raf.length() - TAIL_BYTES).coerceAtLeast(0)
            raf.seek(start)
            val bytes = ByteArray((raf.length() - start).toInt())
            raf.readFully(bytes)
            String(bytes, Charsets.UTF_8)
        }
    }.getOrDefault("")
        .lines()
        .takeLast(150)
        .joinToString("\n")
        .takeLast(MAX_LOG_CHARS)
}

/**
 * Menyusun prompt untuk AI. Tidak ada data akun/token; hanya info perangkat dan log crash.
 */
suspend fun buildCrashPrompt(
    context: Context,
    crashTypeLabel: String,
    message: String,
    messageBody: String,
    logFile: File?
): String = withContext(Dispatchers.IO) {
    val log = logFile?.let(::readLogTail).orEmpty()
    val detail = messageBody.take(3000)
    buildString {
        appendLine("Saya memakai Zynz Launcher (peluncur Minecraft Java Edition untuk Android) dan terjadi crash.")
        appendLine("Tolong analisis penyebabnya dan beri langkah perbaikan yang jelas dan berurutan.")
        appendLine("Awali jawaban dengan: apakah ini bisa saya selesaikan sendiri (mod/versi/RAM/Java/renderer salah) atau bug dari launcher.")
        appendLine()
        appendLine("[LINGKUNGAN]")
        appendLine("- Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("- ABI: ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}")
        appendLine()
        appendLine("[CRASH]")
        appendLine("- Tipe: $crashTypeLabel")
        appendLine("- Pesan: $message")
        if (detail.isNotBlank() && detail != message) {
            appendLine()
            appendLine(detail)
        }
        if (log.isNotBlank()) {
            appendLine()
            appendLine("[CUPLIKAN LOG TERAKHIR]")
            appendLine("```")
            appendLine(log)
            appendLine("```")
        }
    }.trim()
}

/**
 * Menyalin prompt ke clipboard lalu membuka AI yang dipilih.
 * Urutan: kirim teks langsung ke aplikasinya -> buka aplikasinya -> buka versi web.
 * Prompt selalu ada di clipboard sebagai cadangan kalau teks tidak terisi otomatis.
 */
fun openAiWithPrompt(context: Context, provider: AiProvider, prompt: String) {
    copyText(AI_COPY_LABEL, prompt, context, showToast = false)
    Toast.makeText(
        context,
        context.getString(R.string.crash_ask_ai_copied, provider.title),
        Toast.LENGTH_LONG
    ).show()

    // 1) Bagikan teks langsung ke aplikasi AI (kolom pesan terisi otomatis)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, prompt)
        setPackage(provider.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (tryStart(context, send)) return

    // 2) Aplikasi terpasang tapi tidak menerima share: buka biasa, pengguna menempel sendiri
    val launch = context.packageManager.getLaunchIntentForPackage(provider.packageName)
    if (launch != null && tryStart(context, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return

    // 3) Tidak terpasang: buka versi web
    val web = Intent(Intent.ACTION_VIEW, provider.webUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (!tryStart(context, web)) {
        Toast.makeText(context, R.string.crash_ask_ai_failed, Toast.LENGTH_LONG).show()
    }
}

private fun tryStart(context: Context, intent: Intent): Boolean {
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
