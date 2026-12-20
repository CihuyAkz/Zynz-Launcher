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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzColors
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/** Tujuan di sidebar Zynz. Urutannya sama dengan urutan tampil. */
enum class ZynzNav(@StringRes val label: Int, @DrawableRes val icon: Int) {
    PLAY(R.string.zynz_play, R.drawable.ic_play_arrow_filled),
    INSTALLATIONS(R.string.zynz_nav_installations, R.drawable.ic_dashboard_filled),
    SKINS(R.string.zynz_nav_skins, R.drawable.ic_checkroom),
    CONTENT(R.string.zynz_nav_content, R.drawable.ic_extension_outlined),
    TERRACOTTA(R.string.terracotta, R.drawable.ic_group_filled),
    ZYNZTIFY(R.string.zynztify_title, R.drawable.ic_zynztify),
    SETTINGS(R.string.zynz_nav_settings, R.drawable.ic_settings_filled),
}

/** Sidebar hanya tampil di layar lebar (landscape). Layar sempit memakai pil navigasi lama di Home. */
@Composable
fun zynzSidebarVisible(): Boolean = LocalConfiguration.current.screenWidthDp >= 560

/** Status ciut/lebar sidebar, disimpan agar bertahan antar layar dan antar sesi. */
object ZynzSidebarState {
    private const val KEY = "zynzSidebarCollapsed"
    var collapsed by mutableStateOf(runCatching { launcherMMKV().getBoolean(KEY, false) }.getOrDefault(false))
        private set

    fun toggle() {
        collapsed = !collapsed
        runCatching { launcherMMKV().putBoolean(KEY, collapsed).apply() }
    }
}

private val ZynzEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
private val DockShape = RoundedCornerShape(8.dp)
private val ItemShape = RoundedCornerShape(5.dp)
private val SidebarFill = Color(0xF21C1B25)
private val MutedIcon = Color(0xFFC5C1CE)

/**
 * Sidebar kiri bergaya Cubiq (profil di atas, deretan 7 menu yang selalu muat tanpa scroll,
 * tombol ciut/lebar di bawah), tetapi dengan identitas Zynz: aksen lime, font Monocraft/Minecraft Fifty,
 * sudut kecil, label huruf besar, dan garis lime di sisi kiri menu aktif.
 *
 * Tanpa logika sendiri: semua navigasi lewat [onNavigate].
 */
@Composable
fun ZynzSidebar(
    active: ZynzNav,
    account: Account?,
    onNavigate: (ZynzNav) -> Unit,
    modifier: Modifier = Modifier,
    /** false: tidak ada menu yang ditandai aktif (layar di luar daftar menu). */
    activeHighlight: Boolean = true,
) {
    val collapsed = ZynzSidebarState.collapsed
    val width by animateDpAsState(
        targetValue = if (collapsed) 58.dp else 192.dp,
        animationSpec = tween(durationMillis = 180, easing = ZynzEase),
        label = "zynzSidebarWidth",
    )

    Column(
        modifier = modifier
            .then(
                if (collapsed) {
                    // Dock melayang saat ciut
                    Modifier
                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        .width(width)
                        .fillMaxHeight()
                        .clip(DockShape)
                        .background(SidebarFill, DockShape)
                        .border(BorderStroke(1.dp, ZynzColors.Line), DockShape)
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                } else {
                    // Panel penuh saat lebar
                    Modifier
                        .width(width)
                        .fillMaxHeight()
                        .background(SidebarFill)
                        .border(BorderStroke(1.dp, ZynzColors.Line))
                        .padding(vertical = 8.dp, horizontal = 8.dp)
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfilePill(account = account, collapsed = collapsed, onClick = { onNavigate(ZynzNav.SKINS) })

        Spacer(Modifier.height(if (collapsed) 8.dp else 6.dp))

        // Rail menu: ukuran tiap tile mengikuti tinggi yang tersedia, jadi 7 menu selalu terlihat sekaligus
        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val count = ZynzNav.entries.size
            val gap = if (maxHeight < 250.dp) 2.dp else 4.dp
            val tile = ((maxHeight - gap * (count - 1)) / count).coerceIn(26.dp, 40.dp)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ZynzNav.entries.forEach { item ->
                    NavButton(
                        item = item,
                        label = stringResource(item.label).uppercase(),
                        isActive = activeHighlight && item == active,
                        collapsed = collapsed,
                        tile = tile,
                        onClick = { onNavigate(item) },
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        CollapseToggle(collapsed = collapsed)
    }
}

@Composable
private fun ProfilePill(account: Account?, collapsed: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ItemShape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (collapsed) 2.dp else 6.dp, vertical = if (collapsed) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(9.dp),
    ) {
        if (account != null) {
            PlayerFace(account = account, avatarSize = 28.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF2A2933)),
                contentAlignment = Alignment.Center,
            ) {
                Text("?", color = Color.White, fontFamily = ZynzButtonFont, fontSize = 13.sp)
            }
        }
        if (!collapsed) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = account?.username ?: stringResource(R.string.zynz_player),
                    color = Color.White,
                    fontFamily = ZynzButtonFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "ZYNZ LAUNCHER",
                    color = ZynzColors.Lime,
                    fontFamily = ZynzFont,
                    fontSize = 8.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NavButton(
    item: ZynzNav,
    label: String,
    isActive: Boolean,
    collapsed: Boolean,
    tile: Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .then(if (collapsed) Modifier.size(tile) else Modifier.fillMaxWidth().height(tile))
            .clip(ItemShape)
            .then(
                if (isActive) {
                    Modifier
                        .background(ZynzColors.Lime.copy(alpha = 0.16f), ItemShape)
                        .border(BorderStroke(1.dp, ZynzColors.Lime.copy(alpha = 0.7f)), ItemShape)
                } else Modifier
            )
            .clickable(onClick = onClick),
    ) {
        // Garis lime di tepi kiri menu aktif (ciri Zynz, setara penanda aktif di versi HTML)
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .fillMaxHeight(0.6f)
                    .background(ZynzColors.Lime),
            )
        }
        Row(
            modifier = Modifier.align(Alignment.Center).then(if (collapsed) Modifier else Modifier.fillMaxWidth().padding(horizontal = 11.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = label,
                tint = if (isActive) ZynzColors.Lime else MutedIcon,
                modifier = Modifier.size(if (collapsed) 20.dp else 18.dp),
            )
            if (!collapsed) {
                Text(
                    text = label,
                    color = if (isActive) Color.White else MutedIcon,
                    fontFamily = ZynzButtonFont,
                    fontSize = if (tile < 33.dp) 10.sp else 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CollapseToggle(collapsed: Boolean) {
    Row(
        modifier = Modifier
            .then(if (collapsed) Modifier.width(44.dp) else Modifier.fillMaxWidth())
            .height(24.dp)
            .clip(ItemShape)
            .background(ZynzColors.Lime.copy(alpha = 0.12f), ItemShape)
            .border(BorderStroke(1.dp, ZynzColors.Lime.copy(alpha = 0.45f)), ItemShape)
            .clickable { ZynzSidebarState.toggle() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(if (collapsed) R.drawable.ic_arrow_right_rounded else R.drawable.ic_arrow_left_rounded),
            contentDescription = stringResource(if (collapsed) R.string.zynz_sidebar_expand else R.string.zynz_sidebar_collapse),
            tint = ZynzColors.Lime,
            modifier = Modifier.size(14.dp),
        )
    }
}
