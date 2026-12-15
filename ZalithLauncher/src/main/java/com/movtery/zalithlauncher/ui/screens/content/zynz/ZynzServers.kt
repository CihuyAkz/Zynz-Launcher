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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/*
 * Servers gaya Zynz (`.servers-screen` pada HTML: judul halaman, kartu SAVED SERVERS, kartu kosong).
 * Daftar, ping, tombol main/ubah/hapus tetap dari ServerListScreen; ini hanya judul dan state kosong.
 */

/** Judul halaman + label SAVED SERVERS. [count] null saat belum ada data. */
@Composable
fun ZynzServersHeading(count: Int?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(R.string.zynz_servers_title),
            color = Color(0xFFF5F3F8), fontFamily = ZynzButtonFont, fontSize = 22.sp,
        )
        Text(
            stringResource(R.string.zynz_servers_subtitle),
            color = Color(0xFFBDB9C7), fontFamily = ZynzFont, fontSize = 9.sp,
        )
        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.zynz_servers_saved),
                color = Color(0xFFF3F0F7), fontFamily = ZynzButtonFont, fontSize = 13.sp,
            )
            if (count != null) {
                Text(
                    stringResource(R.string.zynz_servers_count, count),
                    color = Color(0xFFA8DB86), fontFamily = ZynzFont, fontSize = 8.sp,
                )
            }
        }
    }
}

/** Kartu "No server selected" dengan simbol ◎ dan chip EMPTY. */
@Composable
fun ZynzServersEmpty(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().padding(14.dp)) {
        val shape = RoundedCornerShape(5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xC72C2A37))
                .border(BorderStroke(1.dp, Color(0x1CFFFFFF)), shape)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(27.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x597B4FB7)),
                contentAlignment = Alignment.Center,
            ) {
                Text("◎", color = Color(0xFFE0CAFA), fontSize = 17.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.zynz_servers_empty_title),
                    color = Color(0xFFF3F0F7), fontFamily = ZynzButtonFont, fontSize = 11.sp,
                )
                Text(
                    stringResource(R.string.zynz_servers_empty_desc),
                    color = Color(0xFFAAA6B4), fontFamily = ZynzFont, fontSize = 8.sp,
                )
            }
            val chip = RoundedCornerShape(3.dp)
            Box(
                modifier = Modifier
                    .clip(chip)
                    .border(BorderStroke(1.dp, Color(0x3BE0AE5E)), chip)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(
                    stringResource(R.string.zynz_servers_empty_chip),
                    color = Color(0xFFE5BD83), fontFamily = ZynzFont, fontSize = 7.sp,
                )
            }
        }
    }
}
