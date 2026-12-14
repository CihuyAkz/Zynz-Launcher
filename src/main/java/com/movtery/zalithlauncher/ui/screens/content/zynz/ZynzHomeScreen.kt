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

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.launcherMMKV
import com.movtery.zalithlauncher.ui.components.VideoPlayer
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzColors
import com.movtery.zalithlauncher.ui.theme.ZynzFont

private const val KEY_LAST_SERVER = "zynzLastServerAddress"

private val PanelShape = RoundedCornerShape(3.dp)

/**
 * Layar Home Zynz, hasil konversi dari home-screen pada file HTML.
 * Semua kontrol memakai data dan aksi asli Zalith 2:
 * akun (AccountsManager), versi (VersionsManager), peluncuran (onLaunchGame)
 * dan quick-play server (onQuickPlayServer).
 */
@Composable
fun ZynzHomeScreen(
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    toAccountManage: () -> Unit,
    toVersionManage: () -> Unit,
    toVersionSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val isRefreshing by VersionsManager.isRefreshing.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize().background(ZynzColors.Background)) {
        // Wallpaper: gambar statis sebagai cadangan, video loop di atasnya
        Image(
            painter = painterResource(R.drawable.zynz_wallpaper),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        VideoPlayer(
            videoUri = Uri.parse("android.resource://${context.packageName}/${R.raw.zynz_wallpaper}"),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66101116), Color(0x00101116), Color(0xB3101116))
                    )
                )
        )

        // Pratinjau pemain interaktif (ketuk, geser untuk memutar, mata mengikuti sentuhan)
        ZynzHomePlayer(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 32.dp, bottom = 8.dp)
                .fillMaxHeight(0.68f)
                .width(190.dp),
        )

        // Logo + sambutan (kiri)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 20.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.zynz_brand),
                contentDescription = "Zynz Launcher",
                modifier = Modifier.height(54.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.zynz_welcome, account?.username ?: stringResource(R.string.zynz_player)),
                color = Color.White,
                fontFamily = ZynzButtonFont,
                fontSize = 22.sp,
            )
            Text(
                text = "ZYNZ LAUNCHER ${BuildConfig.VERSION_NAME}",
                color = ZynzColors.Muted,
                fontFamily = ZynzFont,
                fontSize = 10.sp,
            )
        }

        // Tombol akun (kanan atas)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 24.dp, top = 20.dp)
                .clip3()
                .background(ZynzColors.Panel)
                .border(BorderStroke(1.dp, ZynzColors.Line), PanelShape)
                .clickable(onClick = toAccountManage)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val acc = account
            if (acc != null) {
                PlayerFace(account = acc, avatarSize = 26.dp)
            } else {
                Text("?", color = ZynzColors.Lime, fontFamily = ZynzButtonFont, fontSize = 16.sp)
            }
            Column {
                Text(
                    text = acc?.username ?: stringResource(R.string.account_add_new_account),
                    color = Color.White,
                    fontFamily = ZynzButtonFont,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (acc != null) {
                    Text(
                        text = getAccountTypeName(acc),
                        color = ZynzColors.Muted,
                        fontFamily = ZynzFont,
                        fontSize = 8.sp,
                    )
                }
            }
        }

        // Panel peluncuran (kanan bawah)
        LaunchPanel(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 24.dp)
                .widthIn(max = 420.dp),
            version = version,
            versions = versions,
            isRefreshing = isRefreshing,
            onLaunchGame = onLaunchGame,
            onQuickPlayServer = onQuickPlayServer,
            toVersionManage = toVersionManage,
            toVersionSettings = toVersionSettings,
        )
    }
}

private fun Modifier.clip3(): Modifier = this.then(Modifier.clip(PanelShape))

@Composable
private fun LaunchPanel(
    version: Version?,
    versions: List<Version>,
    isRefreshing: Boolean,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    toVersionManage: () -> Unit,
    toVersionSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var address by rememberSaveable { mutableStateOf(launcherMMKV().getString(KEY_LAST_SERVER, "") ?: "") }
    var menuOpen by remember { mutableStateOf(false) }
    val canPlay = version != null && version.isValid() && !isRefreshing
    val canJoin = canPlay && address.isNotBlank()

    fun joinServer() {
        val target = address.trim()
        if (!canJoin || target.isEmpty()) return
        launcherMMKV().putString(KEY_LAST_SERVER, target).apply()
        onQuickPlayServer(version, target)
    }

    Column(
        modifier = modifier
            .clip3()
            .background(ZynzColors.Panel)
            .border(BorderStroke(1.dp, ZynzColors.Line), PanelShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // SERVER
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.zynz_server),
                color = ZynzColors.Muted, fontFamily = ZynzButtonFont, fontSize = 10.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.zynz_manage),
                color = ZynzColors.Lime, fontFamily = ZynzButtonFont, fontSize = 10.sp,
                modifier = Modifier.clickable(enabled = version != null, onClick = toVersionSettings),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(stringResource(R.string.zynz_server_hint), fontFamily = ZynzFont, fontSize = 11.sp)
                },
                textStyle = MaterialTheme.typography.bodySmall,
                shape = PanelShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0x33000000),
                    unfocusedContainerColor = Color(0x33000000),
                    focusedIndicatorColor = ZynzColors.Lime,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { joinServer() }),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.zynz_join),
                color = if (canJoin) ZynzColors.Lime else ZynzColors.Muted.copy(alpha = 0.5f),
                fontFamily = ZynzButtonFont, fontSize = 11.sp,
                modifier = Modifier.clickable(enabled = canJoin, onClick = ::joinServer).padding(6.dp),
            )
        }

        HorizontalDivider(color = ZynzColors.Line)

        // MINECRAFT VERSION
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (version != null) {
                VersionIconImage(version = version, modifier = Modifier.size(40.dp))
            } else {
                Image(painterResource(R.drawable.zynz_version_icon), null, Modifier.size(40.dp).alpha(0.6f))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.zynz_minecraft_version),
                    color = ZynzColors.Muted, fontFamily = ZynzButtonFont, fontSize = 9.sp,
                )
                Box {
                    Column(Modifier.clickable { if (versions.isEmpty()) toVersionManage() else menuOpen = true }) {
                        Text(
                            text = version?.getVersionName() ?: stringResource(R.string.zynz_no_instance),
                            color = Color.White, fontFamily = ZynzButtonFont, fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (version != null && version.isValid()) version.getVersionSummary()
                            else stringResource(R.string.zynz_create_to_start),
                            color = ZynzColors.Muted, fontFamily = ZynzFont, fontSize = 9.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        Text(
                            stringResource(R.string.zynz_installed_instances),
                            color = ZynzColors.Muted, fontFamily = ZynzButtonFont, fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        versions.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v.getVersionName(), fontFamily = ZynzFont, fontSize = 12.sp) },
                                onClick = {
                                    if (v != version) VersionsManager.saveVersion(v)
                                    menuOpen = false
                                },
                            )
                        }
                        HorizontalDivider(color = ZynzColors.Line)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "＋ " + stringResource(R.string.zynz_create_instance),
                                    color = ZynzColors.Lime, fontFamily = ZynzButtonFont, fontSize = 11.sp,
                                )
                            },
                            onClick = { menuOpen = false; toVersionManage() },
                        )
                    }
                }
            }
        }
        if (isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth())

        // PLAY
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip3()
                .background(
                    Brush.verticalGradient(
                        if (canPlay) listOf(ZynzColors.Lime, ZynzColors.LimeDark)
                        else listOf(Color(0xFF3A3944), Color(0xFF2A2933))
                    )
                )
                .border(BorderStroke(2.dp, Color(0x66000000)), PanelShape)
                .clickable(enabled = canPlay) { onLaunchGame(null) },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_arrow_filled),
                    contentDescription = null,
                    tint = if (canPlay) Color(0xFF0B2100) else ZynzColors.Muted,
                )
                Text(
                    stringResource(R.string.zynz_play),
                    color = if (canPlay) Color(0xFF0B2100) else ZynzColors.Muted,
                    fontFamily = ZynzButtonFont, fontSize = 16.sp,
                )
            }
        }
    }
}
