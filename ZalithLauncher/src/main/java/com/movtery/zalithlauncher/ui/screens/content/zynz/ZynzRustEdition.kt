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

package com.movtery.zalithlauncher.ui.screens.content.zynz

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.horizon.HorizonEngine
import com.movtery.zalithlauncher.game.horizon.RustApi
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

private const val KEY_RUST_API = "zynzRustApi"

/**
 * Pilih API mesin Rust. Horizon belum tersedia (Coming Soon); Sunrise adalah pilihan saat ini dan langsung
 * membuka mesin. Pilihan terakhir diingat untuk membuka ulang dialog dengan kartu yang sama terpilih.
 */
@Composable
fun RustEditionDialog(
    account: Account?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val availability = remember { HorizonEngine.availability(context) }
    val ready = availability is HorizonEngine.Availability.Ready
    val last = remember { launcherMMKV().getString(KEY_RUST_API, RustApi.SUNRISE.id) }

    Dialog(onDismissRequest = onDismiss) {
        OrePanel(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.zynz_rust_title),
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 14.sp,
                )
                Text(
                    stringResource(R.string.zynz_rust_choose),
                    color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 10.sp,
                )

                // Horizon: Coming Soon (tidak bisa dipilih)
                RustApiCard(
                    title = stringResource(R.string.zynz_rust_horizon),
                    description = stringResource(R.string.zynz_rust_horizon_desc),
                    badge = stringResource(R.string.zynz_rust_coming_soon),
                    badgeColor = OreColors.Gold,
                    enabled = false,
                    selected = false,
                    onClick = {},
                )

                // Sunrise: pilihan saat ini
                RustApiCard(
                    title = stringResource(R.string.zynz_rust_sunrise),
                    description = stringResource(
                        if (ready) R.string.zynz_rust_sunrise_desc
                        else (availability as HorizonEngine.Availability.Unavailable).reason
                    ),
                    badge = stringResource(if (ready) R.string.zynz_rust_available else R.string.zynz_rust_unavailable),
                    badgeColor = if (ready) OreColors.GreenLight else OreColors.TextMuted,
                    enabled = ready,
                    selected = last == RustApi.SUNRISE.id,
                    onClick = {
                        launcherMMKV().putString(KEY_RUST_API, RustApi.SUNRISE.id).apply()
                        if (HorizonEngine.launch(context, account)) onDismiss()
                    },
                )

                if (ready) {
                    Text(
                        text = when {
                            account == null -> stringResource(R.string.zynz_rust_account_none)
                            account.isLocalAccount() -> stringResource(R.string.zynz_rust_account_offline, account.username)
                            else -> stringResource(R.string.zynz_rust_account_online)
                        },
                        color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 9.sp,
                    )
                    Text(
                        stringResource(R.string.zynz_rust_first_run),
                        color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 9.sp,
                    )
                }

                // Syarat lisensi Sunrise (Additional Terms 3e): menyatakan berbasis Sunrise, dengan tautan, dan "unofficial".
                val uriHandler = LocalUriHandler.current
                Text(
                    stringResource(R.string.zynz_rust_based_on),
                    color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 9.sp,
                    modifier = Modifier.clickable { uriHandler.openUri("https://github.com/sunrise-org/sunrise") },
                )

                OreButton(
                    text = stringResource(R.string.zynz_rust_close),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun RustApiCard(
    title: String,
    description: String,
    badge: String,
    badgeColor: Color,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .oreBevel(
                fill = if (selected && enabled) OreColors.Green else OreColors.PanelLight,
                light = if (selected && enabled) OreColors.GreenLight else OreColors.Gray,
                dark = if (selected && enabled) OreColors.GreenDark else OreColors.Outline,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(34.dp).oreBevel(OreColors.Inset, OreColors.PanelLight, OreColors.Panel, bevel = 1.dp, sunken = true),
            contentAlignment = Alignment.Center,
        ) {
            Text(title.take(1), color = Color.White, fontFamily = ZynzButtonFont, fontSize = 16.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontFamily = ZynzButtonFont, fontSize = 13.sp)
            Spacer(Modifier.height(3.dp))
            Text(
                description,
                color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 9.sp,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(badge, color = badgeColor, fontFamily = ZynzButtonFont, fontSize = 9.sp, modifier = Modifier.width(78.dp))
    }
}
