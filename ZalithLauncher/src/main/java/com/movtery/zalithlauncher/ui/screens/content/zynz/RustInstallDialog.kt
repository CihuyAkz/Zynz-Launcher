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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.horizon.RustInstaller
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

private val Panel = Color(0xF21D1C25)
private val Line = Color(0x21FFFFFF)
private val Soft = Color(0xFFAAA6B4)
private val Dim = Color(0xFF9692A0)
private val LimeC = Color(0xFFA8DB86)
private val LimeDark = Color(0xFF4C9137)
private val TrackC = Color(0xFF272531)
private val ErrorC = Color(0xFFE88A8A)

/**
 * Dialog pemasangan file game Rust Edition, dijalankan Zynz (bukan layar penyiapan Starling): unduh, runtime Java,
 * ekstrak, siapkan. Berjalan sendiri begitu tampil; [onFinished] dipanggil dengan true bila file game sudah siap
 * (atau sudah siap sejak awal), false bila gagal atau dibatalkan. Menutup dialog lewat CANCEL menghentikan pemasangan;
 * unduhan yang sudah ada dilanjutkan pada percobaan berikutnya.
 */
@Composable
fun RustInstallDialog(
    onFinished: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val finished by rememberUpdatedState(onFinished)
    var status by remember { mutableStateOf(RustInstaller.Status(RustInstaller.Phase.Check)) }
    var failure by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    val failedGeneric = stringResource(R.string.zynz_rust_install_err_generic)

    // Tanpa tombol tutup: batalnya coroutine ini (dialog hilang dari komposisi) meminta mesin berhenti.
    LaunchedEffect(attempt) {
        failure = null
        val result = RustInstaller.install(context) { status = it }
        when (result) {
            is RustInstaller.Result.Success -> finished(true)
            is RustInstaller.Result.Cancelled -> finished(false)
            is RustInstaller.Result.Failure -> {
                failure = result.message
                    ?: result.reason?.let { context.getString(it) }
                    ?: failedGeneric
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            // Menelan sentuhan di belakang dialog.
            .clickable(enabled = true, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Panel)
                .border(BorderStroke(1.dp, Line), RoundedCornerShape(5.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Label(stringResource(R.string.zynz_rust_install_title), LimeC, 13.sp, button = true)

            val err = failure
            if (err != null) {
                Label(stringResource(R.string.zynz_rust_install_failed), ErrorC, 10.sp)
                Label(err, Dim, 9.sp, maxLines = 6)
                Row2(
                    left = stringResource(R.string.zynz_rust_install_close) to { finished(false) },
                    right = stringResource(R.string.zynz_rust_install_retry) to { attempt++ },
                )
            } else {
                val fraction = fractionOf(status)
                Label(phaseText(status), Soft, 10.sp)
                ProgressBar(fraction)
                detailText(status)?.let { Label(it, Dim, 9.sp, maxLines = 2) }
                Label(stringResource(R.string.zynz_rust_install_note), Dim, 9.sp, maxLines = 3)
                Row2(
                    left = stringResource(R.string.generic_cancel) to { finished(false) },
                    right = null,
                )
            }
        }
    }
}

private fun fractionOf(s: RustInstaller.Status): Float? = when (s.phase) {
    RustInstaller.Phase.Download, RustInstaller.Phase.Java ->
        if (s.total > 0) (s.done.toDouble() / s.total).toFloat().coerceIn(0f, 1f) else null
    RustInstaller.Phase.Done -> 1f
    else -> null
}

@Composable
private fun phaseText(s: RustInstaller.Status): String = stringResource(
    when (s.phase) {
        RustInstaller.Phase.Check -> R.string.zynz_rust_install_phase_check
        RustInstaller.Phase.Download -> R.string.zynz_rust_install_phase_download
        RustInstaller.Phase.Java -> R.string.zynz_rust_install_phase_java
        RustInstaller.Phase.Unpack -> R.string.zynz_rust_install_phase_unpack
        RustInstaller.Phase.Prepare -> R.string.zynz_rust_install_phase_prepare
        RustInstaller.Phase.Cleanup -> R.string.zynz_rust_install_phase_cleanup
        else -> R.string.zynz_rust_install_phase_check
    }
)

private fun detailText(s: RustInstaller.Status): String? = when (s.phase) {
    RustInstaller.Phase.Download, RustInstaller.Phase.Java ->
        if (s.total > 0) "${mb(s.done)} / ${mb(s.total)} MB  (${(s.done * 100 / s.total)}%)" else null
    RustInstaller.Phase.Prepare -> s.message.takeIf { it.isNotBlank() }
    else -> null
}

private fun mb(bytes: Long) = bytes / 1_000_000

@Composable
private fun ProgressBar(fraction: Float?) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(shape)
            .background(TrackC)
    ) {
        // Tanpa pecahan yang diketahui (ekstrak, siapkan): bilah penuh yang lebih redup.
        Box(
            Modifier
                .fillMaxWidth(fraction ?: 1f)
                .height(6.dp)
                .background(if (fraction == null) LimeDark else LimeC)
        )
    }
}

@Composable
private fun Row2(left: Pair<String, () -> Unit>, right: Pair<String, () -> Unit>?) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DialogButton(left.first, Soft, left.second, Modifier.weight(1f))
        if (right != null) DialogButton(right.first, LimeC, right.second, Modifier.weight(1f))
    }
}

@Composable
private fun DialogButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .border(BorderStroke(1.dp, Line), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Label(text, color, 10.sp, button = true) }
}

@Composable
private fun Label(
    text: String,
    color: Color,
    size: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    button: Boolean = false,
    maxLines: Int = 2,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = if (button) ZynzButtonFont else ZynzFont,
        fontSize = size,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
