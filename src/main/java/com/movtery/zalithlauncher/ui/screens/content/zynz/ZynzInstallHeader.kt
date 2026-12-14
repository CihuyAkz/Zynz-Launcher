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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzColors
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/**
 * Header layar Installations versi Zynz (install-page-heading pada HTML):
 * kicker GAME LIBRARY, judul, deskripsi, dan tombol NEW INSTALLATION.
 * [onInstall] membuka layar unduh game asli Zalith.
 */
@Composable
fun ZynzInstallHeader(
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(3.dp)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.zynz_game_library),
                    color = ZynzColors.Lime, fontFamily = ZynzButtonFont, fontSize = 10.sp,
                )
                Text(
                    stringResource(R.string.zynz_installations),
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 24.sp,
                )
                Text(
                    stringResource(R.string.zynz_installations_desc),
                    color = ZynzColors.Muted, fontFamily = ZynzFont, fontSize = 10.sp,
                )
            }
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(ZynzColors.Lime, ZynzColors.LimeDark)))
                    .border(BorderStroke(2.dp, Color(0x66000000)), shape)
                    .clickable(onClick = onInstall)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("＋", color = Color(0xFF0B2100), fontFamily = ZynzButtonFont, fontSize = 14.sp)
                Text(
                    stringResource(R.string.zynz_new_installation),
                    color = Color(0xFF0B2100), fontFamily = ZynzButtonFont, fontSize = 11.sp,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                stringResource(R.string.zynz_your_installations),
                color = ZynzColors.Muted, fontFamily = ZynzButtonFont, fontSize = 10.sp,
            )
            Text(
                stringResource(R.string.zynz_choose_profile),
                color = ZynzColors.Muted.copy(alpha = 0.7f), fontFamily = ZynzFont, fontSize = 9.sp,
            )
        }
    }
}
