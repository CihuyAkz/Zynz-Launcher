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

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.Task
import com.movtery.zalithlauncher.coroutine.TaskFlowExecutor
import com.movtery.zalithlauncher.coroutine.TitledTask
import com.movtery.zalithlauncher.game.horizon.RustInstaller
import com.movtery.zalithlauncher.ui.AndroidStringText
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.components.SimpleAlertDialog
import com.movtery.zalithlauncher.ui.screens.content.elements.TitleTaskFlowDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.transformWhile

private class RustInstallFailure(message: String) : RuntimeException(message)

/**
 * Pemasangan file game Rust Edition lewat sistem tugas yang sama dengan instalasi game Java
 * ([TaskFlowExecutor] + [TitleTaskFlowDialog]), sehingga tampilannya sama: judul, penghitung langkah,
 * tombol Hide dan "Show details".
 *
 * [RustInstaller.install] tetap satu pekerjaan utuh (mesin Rust yang mengerjakannya di prosesnya sendiri).
 * Statusnya diteruskan lewat [status], lalu tiap langkah di bawah menunggu fasenya lewat dan menampilkan
 * progresnya. Fase yang dilewati mesin (misal runtime Java sudah ada) langsung dianggap selesai.
 */
private class RustInstallFlow(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    val executor = TaskFlowExecutor(scope)
    private val status = MutableStateFlow(RustInstaller.Status(RustInstaller.Phase.Check))
    private var installJob: Deferred<Unit>? = null
    @Volatile private var cancelledByUs = false

    /** Menjalankan pemasang sekali; hasil akhirnya diubah menjadi status terminal agar semua langkah ikut selesai. */
    private fun ensureStarted() {
        if (installJob != null) return
        installJob = scope.async(Dispatchers.Default) {
            val result = RustInstaller.install(context) { status.value = it }
            status.value = when (result) {
                is RustInstaller.Result.Success -> RustInstaller.Status(RustInstaller.Phase.Done)
                is RustInstaller.Result.Cancelled -> RustInstaller.Status(RustInstaller.Phase.Cancelled)
                is RustInstaller.Result.Failure -> RustInstaller.Status(
                    RustInstaller.Phase.Failed,
                    message = result.message
                        ?: result.reason?.let { context.getString(it) }
                        ?: context.getString(R.string.zynz_rust_install_err_generic)
                )
            }
        }
    }

    fun cancel() {
        cancelledByUs = true
        executor.cancel()
        //membatalkan coroutine pemasang membuat RustInstaller meminta mesin berhenti
        installJob?.cancel()
    }

    private fun phaseTask(
        title: AndroidStringText,
        phase: RustInstaller.Phase,
        update: (Task, RustInstaller.Status) -> Unit = { _, _ -> },
    ): TitledTask = TitledTask(
        title = title,
        task = Task.runTask(dispatcher = Dispatchers.Default, task = { task ->
            ensureStarted()
            task.updateProgress(-1f)
            status.transformWhile { s ->
                emit(s)
                s.phase.ordinal <= phase.ordinal
            }.collect { s ->
                when (s.phase) {
                    RustInstaller.Phase.Failed -> throw RustInstallFailure(s.message)
                    RustInstaller.Phase.Cancelled -> throw CancellationException("Rust install cancelled")
                    else -> update(task, s)
                }
            }
            task.updateProgress(1f)
        })
    )

    /** Progres unduhan: bilah + "14 / 38 MB (39%)". */
    private fun downloadUpdate(task: Task, s: RustInstaller.Status) {
        if (s.total > 0) {
            task.updateProgress((s.done.toDouble() / s.total).toFloat())
            task.updateMessage(
                androidText("${s.done / 1_000_000} / ${s.total / 1_000_000} MB  (${s.done * 100 / s.total}%)")
            )
        } else {
            task.updateProgress(-1f)
        }
    }

    fun start(onComplete: () -> Unit, onError: (Throwable) -> Unit, onCancel: () -> Unit) {
        executor.addPhase(
            TaskFlowExecutor.TaskPhase(
                tasks = listOf(
                    phaseTask(androidText(R.string.zynz_rust_install_phase_check), RustInstaller.Phase.Check),
                    phaseTask(androidText(R.string.zynz_rust_install_phase_download), RustInstaller.Phase.Download, ::downloadUpdate),
                    phaseTask(androidText(R.string.zynz_rust_install_phase_java), RustInstaller.Phase.Java, ::downloadUpdate),
                    phaseTask(androidText(R.string.zynz_rust_install_phase_unpack), RustInstaller.Phase.Unpack),
                    phaseTask(androidText(R.string.zynz_rust_install_phase_prepare), RustInstaller.Phase.Cleanup) { task, s ->
                        task.updateMessage(
                            when (s.phase) {
                                RustInstaller.Phase.Prepare -> s.message.takeIf { it.isNotBlank() }?.let { androidText(it) }
                                RustInstaller.Phase.Cleanup -> androidText(R.string.zynz_rust_install_phase_cleanup)
                                else -> null
                            }
                        )
                    },
                )
            )
        )
        //Setelah dibatalkan dari sisi UI (Cancel, Retry, dialog ditutup) tidak ada callback yang boleh menyusul.
        executor.executePhasesAsync(
            onComplete = { if (!cancelledByUs) onComplete() },
            onError = { if (!cancelledByUs) onError(it) },
            onCancel = { if (!cancelledByUs) onCancel() },
        )
    }
}

/**
 * Dialog pemasangan file game Rust Edition. Berjalan sendiri begitu tampil; [onFinished] dipanggil dengan true bila
 * file game sudah siap (atau sudah siap sejak awal), false bila gagal atau dibatalkan. Menutup dialog lewat Cancel
 * menghentikan pemasangan; unduhan yang sudah ada dilanjutkan pada percobaan berikutnya.
 */
@Composable
fun RustInstallDialog(
    onFinished: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val finished by rememberUpdatedState(onFinished)
    var attempt by remember { mutableStateOf(0) }
    var failure by remember { mutableStateOf<String?>(null) }
    val failedGeneric = stringResource(R.string.zynz_rust_install_err_generic)

    val flow = remember(attempt) { RustInstallFlow(context.applicationContext, scope) }

    LaunchedEffect(flow) {
        failure = null
        flow.start(
            //callback datang dari thread IO; kembalikan ke main sebelum menyentuh UI/meluncurkan game
            onComplete = { scope.launch { finished(true) } },
            onError = { th -> scope.launch { failure = th.message ?: failedGeneric } },
            onCancel = { scope.launch { finished(false) } },
        )
    }
    //dialog hilang dari komposisi (selesai/ditutup): pastikan mesin dan tugasnya berhenti
    androidx.compose.runtime.DisposableEffect(flow) {
        onDispose { flow.cancel() }
    }

    val err = failure
    if (err != null) {
        SimpleAlertDialog(
            title = stringResource(R.string.zynz_rust_install_failed),
            text = err,
            confirmText = stringResource(R.string.zynz_rust_install_retry),
            dismissText = stringResource(R.string.zynz_rust_install_close),
            dismissByDialog = false,
            onConfirm = { attempt++ },
            onDismiss = { finished(false) },
        )
    } else {
        val tasks by flow.executor.tasksFlow.collectAsStateWithLifecycle()
        if (tasks.isNotEmpty()) {
            TitleTaskFlowDialog(
                title = stringResource(R.string.zynz_rust_install_title),
                tasks = tasks,
                onCancel = {
                    flow.cancel()
                    finished(false)
                },
            )
        }
    }
}
