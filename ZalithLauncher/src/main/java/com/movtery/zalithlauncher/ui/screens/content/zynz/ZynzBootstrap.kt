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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.components.InstallableItem
import com.movtery.zalithlauncher.ui.components.animated
import com.movtery.zalithlauncher.ui.components.rememberAnimatedContext
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/*
 * Bootstrap pertama kali (.zynz-bootstrap-*) untuk `UnpackScreen`.
 * Data tetap dari `InstallableItem` (state + taskMessage). Tombol memanggil `onAgreeClick` asli,
 * jadi proses ekstraksi tidak berubah. Panel "log" hanya merangkum pesan tugas yang sedang tampil;
 * riwayat log penuh tidak disimpan.
 */

private val StatusPurple = Color(0xFFD4B8ED)
private val StatusLime = Color(0xFFACD995)
private val StatusRed = Color(0xFFEF9999)
private val StatusAmber = Color(0xFFE5BD83)

@Composable
fun ZynzUnpackLayout(
    items: List<InstallableItem>,
    isVisible: Boolean,
    onAgreeClick: () -> Unit,
) {
    val states = items.map { it.state.collectAsStateWithLifecycle().value }
    val total = items.size
    val finished = states.count { it == InstallableItem.State.FINISHED }
    val installing = states.any { it == InstallableItem.State.RUNNING }
    val hasFailed = states.any { it == InstallableItem.State.FAILED }
    val canStart = !installing && states.any {
        it == InstallableItem.State.NOT_STARTED ||
            it == InstallableItem.State.PENDING ||
            it == InstallableItem.State.FAILED
    }

    val ctx = rememberAnimatedContext(isVisible = isVisible)
    val shape = RoundedCornerShape(7.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .animated(ctx)
            .clip(shape)
            .background(Color(0xF2171820))
            .border(BorderStroke(1.dp, Color(0x24FFFFFF)), shape),
    ) {
        BootstrapHeader(installing = installing, hasFailed = hasFailed, done = total > 0 && finished == total)
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1AFFFFFF)))
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            TasksPane(
                modifier = Modifier.weight(1.24f).fillMaxHeight(),
                items = items,
                states = states,
                finished = finished,
                installing = installing,
            )
            Box(Modifier.fillMaxHeight().width(1.dp).background(Color(0x17FFFFFF)))
            SidePane(
                modifier = Modifier.weight(0.76f).fillMaxHeight(),
                items = items,
                states = states,
                installing = installing,
                hasFailed = hasFailed,
                canStart = canStart,
                onAgreeClick = onAgreeClick,
            )
        }
    }
}

@Composable
private fun BootstrapHeader(installing: Boolean, hasFailed: Boolean, done: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x05FFFFFF))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF9BD66C), Color(0xFF477E3C))))
                    .border(BorderStroke(1.dp, Color(0x47FFFFFF)), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("Z", color = Color(0xFF152313), fontFamily = ZynzButtonFont, fontSize = 25.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.zynz_boot_brand),
                    color = Color(0xFFF5F0F6), fontFamily = ZynzButtonFont, fontSize = 13.sp,
                )
                Text(
                    stringResource(R.string.zynz_boot_brand_sub),
                    color = Color(0xFF918B99), fontFamily = ZynzFont, fontSize = 7.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Penanda status (pengganti "NATIVE CORE OFFLINE"): di app native inti selalu terhubung
        val (label, tone) = when {
            hasFailed -> R.string.zynz_boot_state_failed to StatusRed
            done -> R.string.zynz_boot_state_ready to StatusLime
            installing -> R.string.zynz_boot_state_installing to StatusPurple
            else -> R.string.zynz_boot_state_waiting to StatusAmber
        }
        val chipShape = RoundedCornerShape(3.dp)
        Row(
            modifier = Modifier
                .clip(chipShape)
                .background(tone.copy(alpha = 0.08f))
                .border(BorderStroke(1.dp, tone.copy(alpha = 0.28f)), chipShape)
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(tone))
            Text(stringResource(label), color = tone, fontFamily = ZynzButtonFont, fontSize = 8.sp)
        }
    }
}

@Composable
private fun TasksPane(
    modifier: Modifier,
    items: List<InstallableItem>,
    states: List<InstallableItem.State>,
    finished: Int,
    installing: Boolean,
) {
    val total = items.size
    val fraction = if (total == 0) 0f else finished.toFloat() / total
    val animated by animateFloatAsState(fraction, label = "zynzBootProgress")

    Column(
        modifier = modifier.padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 11.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    stringResource(R.string.zynz_boot_eyebrow),
                    color = Color(0xFFB8A0D0), fontFamily = ZynzFont, fontSize = 8.sp,
                )
                Text(
                    stringResource(R.string.zynz_boot_title),
                    color = Color(0xFFF4F0F6), fontFamily = ZynzButtonFont, fontSize = 20.sp,
                )
                Text(
                    stringResource(R.string.zynz_boot_desc),
                    color = Color(0xFFAAA4B1), fontFamily = ZynzFont, fontSize = 8.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            BootChip(stringResource(R.string.zynz_boot_count, finished, total))
        }

        // Progress
        val barShape = RoundedCornerShape(5.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .clip(barShape)
                .background(Color(0x06FFFFFF))
                .border(BorderStroke(1.dp, Color(0x17FFFFFF)), barShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(
                        if (installing) R.string.zynz_boot_progress_installing
                        else if (total > 0 && finished == total) R.string.zynz_boot_progress_done
                        else R.string.zynz_boot_progress_waiting
                    ),
                    color = Color(0xFFC7C1CD), fontFamily = ZynzFont, fontSize = 8.sp,
                )
                Text(
                    "${(fraction * 100).toInt()}%",
                    color = Color(0xFFE8E3EC), fontFamily = ZynzFont, fontSize = 8.sp,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x17FFFFFF))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(animated)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF579A42), Color(0xFFA9DC7D))))
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            items(items.size) { index ->
                ZynzTaskRow(item = items[index], state = states[index])
            }
        }
    }
}

@Composable
private fun BootChip(text: String) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .border(BorderStroke(1.dp, Color(0x1CFFFFFF)), shape)
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        Text(text, color = Color(0xFFC5BDCA), fontFamily = ZynzFont, fontSize = 8.sp, maxLines = 1)
    }
}

@Composable
private fun ZynzTaskRow(item: InstallableItem, state: InstallableItem.State) {
    val message by item.task.taskMessage.collectAsStateWithLifecycle()

    val tone: Color
    val bg: Color
    val border: Color
    val statusRes: Int
    when (state) {
        InstallableItem.State.RUNNING -> {
            tone = Color(0xFFD5B8EF); bg = Color(0x13976FC0); border = Color(0x4DB08FD3)
            statusRes = R.string.zynz_boot_status_running
        }
        InstallableItem.State.FINISHED -> {
            tone = Color(0xFF9FDA7F); bg = Color(0x0977D34C); border = Color(0x2B77D34C)
            statusRes = R.string.zynz_boot_status_done
        }
        InstallableItem.State.FAILED -> {
            tone = Color(0xFFF08B8B); bg = Color(0x0EE76767); border = Color(0x47E76767)
            statusRes = R.string.zynz_boot_status_failed
        }
        InstallableItem.State.PENDING -> {
            tone = Color(0xFFA9A1B2); bg = Color(0x06FFFFFF); border = Color(0x13FFFFFF)
            statusRes = R.string.zynz_boot_status_queued
        }
        else -> {
            tone = Color(0xFFA9A1B2); bg = Color(0x06FFFFFF); border = Color(0x13FFFFFF)
            statusRes = R.string.zynz_boot_status_waiting
        }
    }
    val statusTone = when (state) {
        InstallableItem.State.RUNNING -> StatusPurple
        InstallableItem.State.FINISHED -> StatusLime
        InstallableItem.State.FAILED -> StatusRed
        else -> StatusAmber
    }

    val shape = RoundedCornerShape(5.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, border), shape)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val iconShape = RoundedCornerShape(4.dp)
        Box(
            modifier = Modifier
                .size(29.dp)
                .clip(iconShape)
                .background(Color(0x09FFFFFF))
                .border(BorderStroke(1.dp, tone.copy(alpha = 0.3f)), iconShape),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                InstallableItem.State.RUNNING -> CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = Color(0xFFD2B5EC),
                    trackColor = Color(0x40D0B9EB),
                    strokeWidth = 2.dp,
                )
                InstallableItem.State.FINISHED -> Text("✓", color = tone, fontSize = 13.sp)
                InstallableItem.State.FAILED -> Text("!", color = tone, fontFamily = ZynzButtonFont, fontSize = 13.sp)
                else -> Text(taskGlyph(item.name), color = tone, fontFamily = ZynzButtonFont, fontSize = 11.sp, maxLines = 1)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                item.name,
                color = Color(0xFFECE7F0), fontFamily = ZynzButtonFont, fontSize = 9.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val detail = if (state == InstallableItem.State.RUNNING || state == InstallableItem.State.FAILED) {
                message ?: item.summary
            } else item.summary
            detail?.let {
                Text(
                    it,
                    color = Color(0xFF9892A0), fontFamily = ZynzFont, fontSize = 7.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val statusShape = RoundedCornerShape(3.dp)
        Box(
            modifier = Modifier
                .clip(statusShape)
                .border(BorderStroke(1.dp, statusTone.copy(alpha = 0.26f)), statusShape)
                .padding(horizontal = 7.dp, vertical = 5.dp),
        ) {
            Text(stringResource(statusRes), color = statusTone, fontFamily = ZynzFont, fontSize = 7.sp, maxLines = 1)
        }
    }
}

/** Huruf/angka di kotak ikon: "Java Runtime 17" jadi "17", selain itu huruf pertama. */
private fun taskGlyph(name: String): String {
    Regex("^Java.*?(\\d+)$").find(name.trim())?.let { return it.groupValues[1] }
    return name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "Z"
}

@Composable
private fun SidePane(
    modifier: Modifier,
    items: List<InstallableItem>,
    states: List<InstallableItem.State>,
    installing: Boolean,
    hasFailed: Boolean,
    canStart: Boolean,
    onAgreeClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .background(Brush.linearGradient(listOf(Color(0x139B79BF), Color(0x0F14161D))))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.zynz_boot_side_eyebrow),
                color = Color(0xFFB8A0D0), fontFamily = ZynzFont, fontSize = 8.sp,
            )
            Text(
                stringResource(R.string.zynz_boot_side_title),
                color = Color(0xFFF2EDF5), fontFamily = ZynzButtonFont, fontSize = 14.sp,
            )
            Text(
                stringResource(
                    if (installing) R.string.splash_screen_installing else R.string.splash_screen_unpack_desc
                ),
                color = Color(0xFFAAA4B1), fontFamily = ZynzFont, fontSize = 8.sp, lineHeight = 15.sp,
            )

            // Log ringkas: pesan tugas yang sedang berjalan / gagal
            val logShape = RoundedCornerShape(4.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(logShape)
                    .background(Color(0x59000000))
                    .border(BorderStroke(1.dp, Color(0x14FFFFFF)), logShape)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.zynz_boot_log),
                    color = Color(0xFF8D879A), fontFamily = ZynzFont, fontSize = 7.sp,
                )
                val active = items.indices.filter {
                    states[it] == InstallableItem.State.RUNNING || states[it] == InstallableItem.State.FAILED
                }
                if (active.isEmpty()) {
                    Text(
                        stringResource(R.string.zynz_boot_log_idle),
                        color = Color(0xFF9892A0), fontFamily = ZynzFont, fontSize = 7.sp,
                    )
                } else {
                    active.forEach { index -> LogLine(items[index], states[index]) }
                }
            }
        }

        val btnShape = RoundedCornerShape(4.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(btnShape)
                .background(if (canStart) Color(0xFF4C9137) else Color(0x14FFFFFF))
                .border(BorderStroke(1.dp, Color(0x29FFFFFF)), btnShape)
                .clickable(enabled = canStart, onClick = onAgreeClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(
                    when {
                        installing -> R.string.zynz_boot_btn_installing
                        hasFailed -> R.string.generic_retry
                        else -> R.string.splash_screen_agree
                    }
                ).uppercase(),
                color = if (canStart) Color.White else Color(0xFF6E6A78),
                fontFamily = ZynzButtonFont, fontSize = 10.sp,
            )
        }
        Text(
            stringResource(R.string.zynz_boot_foot),
            color = Color(0xFF807A89), fontFamily = ZynzFont, fontSize = 6.sp, lineHeight = 10.sp,
        )
        Spacer(Modifier.height(0.dp))
    }
}

@Composable
private fun LogLine(item: InstallableItem, state: InstallableItem.State) {
    val message by item.task.taskMessage.collectAsStateWithLifecycle()
    val failed = state == InstallableItem.State.FAILED
    Text(
        "${item.name}: ${message ?: ""}".trimEnd(' ', ':'),
        color = if (failed) Color(0xFFEF9999) else Color(0xFFBCB6C6),
        fontFamily = ZynzFont, fontSize = 7.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
    )
}
