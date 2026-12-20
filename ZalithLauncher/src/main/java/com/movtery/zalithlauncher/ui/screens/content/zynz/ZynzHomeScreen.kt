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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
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

// Warna dan ukuran dipindahkan dari CSS prototipe (.launch-panel, .top-nav, dst.)
private val PanelShape = RoundedCornerShape(3.dp)
private val LaunchPanelShape = RoundedCornerShape(7.dp)
private val FieldShape = RoundedCornerShape(5.dp)
private val NavShape = RoundedCornerShape(8.dp)
private val NavItemShape = RoundedCornerShape(5.dp)
private val HeaderButtonShape = RoundedCornerShape(7.dp)
private val NavActive = Color(0xFF6744B2)
private val HeaderGlass = Color(0x8014131D)
private val HeaderBorder = Color(0x2BFFFFFF)
private val FieldBg = Color(0x590D0C14)
private val FieldBorder = Color(0x1FFFFFFF)
private val LavenderText = Color(0xFFCBBBE3)

/**
 * Layar Home Zynz, disamakan dengan home-screen pada prototipe HTML:
 * logo kiri atas, pil PLAY / CONTENT di tengah atas, tombol ACCOUNT + pengaturan
 * di kanan atas, sambutan kiri bawah, dan panel peluncuran kanan bawah.
 * Semua kontrol memakai data dan aksi asli Zalith 2.
 */
@Composable
fun ZynzHomeScreen(
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    toAccountManage: () -> Unit,
    toVersionManage: () -> Unit,
    toVersionSettings: () -> Unit,
    modifier: Modifier = Modifier,
    toContent: () -> Unit = {},
    toMultiplayer: () -> Unit = {},
    toZynzTify: () -> Unit = {},
    toSettings: () -> Unit = {},
    openFileManager: () -> Unit = {},
) {
    val context = LocalContext.current
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val isRefreshing by VersionsManager.isRefreshing.collectAsStateWithLifecycle()
    // Layout bergaya Cubiq (sidebar kiri dipasang di MainScreen): logo dan sambutan di tengah atas,
    // pemain di tengah. Layar sempit tetap memakai layout lama dengan pil navigasi di atas.
    val sidebar = zynzSidebarVisible()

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
        // .home-screen::before pada prototipe
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x1A14141F), Color(0x1F0B1016), Color(0x8C080C0F))
                    )
                )
        )

        // Pratinjau pemain interaktif (tambahan di luar prototipe)
        if (sidebar) {
            // Stage tengah, dengan cahaya lime di lantai
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 64.dp)
                    .fillMaxHeight(0.66f)
                    .width(190.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(18.dp)
                        .background(
                            Brush.radialGradient(listOf(Color(0x6677D34C), Color.Transparent)),
                            RoundedCornerShape(50),
                        ),
                )
                ZynzHomePlayer(modifier = Modifier.fillMaxSize())
            }
        } else {
            ZynzHomePlayer(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 32.dp, bottom = 72.dp)
                    .fillMaxHeight(0.58f)
                    .width(150.dp),
            )
        }

        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
            // Logo (kiri atas)
            Image(
                painter = painterResource(R.drawable.zynz_brand),
                contentDescription = "Zynz Launcher",
                modifier = Modifier
                    .align(if (sidebar) Alignment.TopCenter else Alignment.TopStart)
                    .padding(start = if (sidebar) 0.dp else 17.dp, top = 11.dp)
                    .width(if (sidebar) 132.dp else 150.dp)
                    .heightIn(max = if (sidebar) 72.dp else 95.dp),
                contentScale = ContentScale.Fit,
                alignment = if (sidebar) Alignment.TopCenter else Alignment.TopStart,
            )

            // Pil navigasi (tengah atas)
            if (!sidebar) {
                ZynzTopNav(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 17.dp),
                    onContent = toContent,
                    onMultiplayer = toMultiplayer,
                    onZynzTify = toZynzTify,
                )
            }

            // Tombol folder, ACCOUNT dan pengaturan (kanan atas)
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderSquareButton(onClick = openFileManager) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder_filled),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                AccountButton(account = account, onClick = toAccountManage)
                // Dengan sidebar, pengaturan sudah ada di sidebar; gear piksel Zynz tetap dipakai di layar sempit
                if (!sidebar) {
                    HeaderSquareButton(onClick = toSettings) {
                        Image(
                            bitmap = ImageBitmap.imageResource(R.drawable.zynz_gear),
                            contentDescription = null,
                            modifier = Modifier.size(29.dp),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }
            }

            // Sambutan (kiri bawah)
            Column(
                modifier = if (sidebar) {
                    Modifier.align(Alignment.TopCenter).padding(top = 84.dp)
                } else {
                    Modifier.align(Alignment.BottomStart).padding(start = 28.dp, bottom = 30.dp)
                },
                horizontalAlignment = if (sidebar) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                val glow = Shadow(color = Color(0xBF000000), blurRadius = 24f)
                Text(
                    text = stringResource(R.string.zynz_welcome, account?.username ?: stringResource(R.string.zynz_player)),
                    color = Color.White,
                    fontFamily = ZynzFont,
                    fontSize = if (sidebar) 16.sp else 24.sp,
                    style = TextStyle(shadow = glow),
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    Text(
                        text = "ZYNZ LAUNCHER ",
                        color = Color(0xC7FFFFFF),
                        fontFamily = ZynzFont,
                        fontSize = 10.sp,
                        style = TextStyle(shadow = glow),
                    )
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        color = Color.White,
                        fontFamily = ZynzFont,
                        fontSize = 10.sp,
                        style = TextStyle(shadow = glow),
                    )
                }
            }

            // Panel peluncuran (kanan bawah)
            LaunchPanel(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 27.dp, bottom = 22.dp)
                    .width(322.dp),
                account = account,
                version = version,
                versions = versions,
                isRefreshing = isRefreshing,
                onLaunchGame = onLaunchGame,
                onQuickPlayServer = onQuickPlayServer,
                toVersionManage = toVersionManage,
                toVersionSettings = toVersionSettings,
                toCreateInstallation = toContent,
            )
        }
    }
}

@Composable
private fun ZynzTopNav(
    onContent: () -> Unit,
    onMultiplayer: () -> Unit,
    onZynzTify: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(NavShape)
            .background(Color(0x8514131D))
            .border(BorderStroke(1.dp, Color(0x21FFFFFF)), NavShape)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavItem(text = stringResource(R.string.zynz_play), active = true, onClick = {})
        NavItem(text = stringResource(R.string.zynz_nav_content), active = false, onClick = onContent)
        NavItem(text = stringResource(R.string.terracotta).uppercase(), active = false, onClick = onMultiplayer)
        NavIconItem(
            iconRes = R.drawable.ic_zynztify,
            contentDescription = stringResource(R.string.zynztify_title),
            onClick = onZynzTify,
        )
    }
}

/** Tombol ikon kecil (vector/SVG) di bilah navigasi, dipakai untuk ZynzTify. */
@Composable
private fun NavIconItem(@androidx.annotation.DrawableRes iconRes: Int, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(NavItemShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            painter = androidx.compose.ui.res.painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color(0xFFE8E4ED),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun NavItem(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(NavItemShape)
            .background(if (active) NavActive else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (active) Color.White else Color(0xFFE8E4ED),
            fontFamily = ZynzButtonFont,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun HeaderSquareButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(HeaderButtonShape)
            .background(HeaderGlass)
            .border(BorderStroke(1.dp, HeaderBorder), HeaderButtonShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun AccountButton(account: com.movtery.zalithlauncher.game.account.Account?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .widthIn(min = 94.dp)
            .clip(HeaderButtonShape)
            .background(Color(0x9414131D))
            .border(BorderStroke(1.dp, HeaderBorder), HeaderButtonShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (account != null) {
            PlayerFace(account = account, avatarSize = 23.dp)
        } else {
            Text("?", color = Color.White, fontFamily = ZynzButtonFont, fontSize = 14.sp)
        }
        Text(
            text = stringResource(R.string.zynz_account_button),
            color = Color.White,
            fontFamily = ZynzButtonFont,
            fontSize = 9.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun LaunchPanel(
    account: com.movtery.zalithlauncher.game.account.Account?,
    version: Version?,
    versions: List<Version>,
    isRefreshing: Boolean,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    toVersionManage: () -> Unit,
    toVersionSettings: () -> Unit,
    toCreateInstallation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var address by rememberSaveable { mutableStateOf(launcherMMKV().getString(KEY_LAST_SERVER, "") ?: "") }
    var menuOpen by remember { mutableStateOf(false) }
    var serverDialog by remember { mutableStateOf(false) }
    val canPlay = version != null && version.isValid() && !isRefreshing
    val canJoin = canPlay && address.isNotBlank()

    fun joinServer() {
        val target = address.trim()
        if (!canJoin || target.isEmpty()) return
        launcherMMKV().putString(KEY_LAST_SERVER, target).apply()
        serverDialog = false
        onQuickPlayServer(version, target)
    }

    Column(
        modifier = modifier
            .clip(LaunchPanelShape)
            .background(Color(0xD1241D32))
            .border(BorderStroke(1.dp, Color(0x38D8C5F2)), LaunchPanelShape)
            .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 11.dp),
    ) {
        // SERVER  ..........  MANAGE
        Row(Modifier.fillMaxWidth().padding(horizontal = 1.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.zynz_server),
                color = Color.White, fontFamily = ZynzButtonFont, fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.zynz_manage),
                color = LavenderText, fontFamily = ZynzFont, fontSize = 9.sp,
                modifier = Modifier.clickable(enabled = version != null, onClick = toVersionSettings),
            )
        }
        Spacer(Modifier.height(10.dp))

        // Pemilih server
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 47.dp)
                .clip(FieldShape)
                .background(FieldBg)
                .border(BorderStroke(1.dp, FieldBorder), FieldShape)
                .clickable { serverDialog = true }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.size(27.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x597B4FB7)),
                contentAlignment = Alignment.Center,
            ) {
                Text("◎", color = Color(0xFFE0CAFA), fontFamily = ZynzFont, fontSize = 17.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = address.ifBlank { stringResource(R.string.zynz_select_server) },
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 11.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.zynz_choose_destination),
                    color = Color(0xA8F1E7FA), fontFamily = ZynzFont, fontSize = 9.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text("›", color = Color(0xFFDFD2EF), fontFamily = ZynzFont, fontSize = 20.sp)
        }
        Spacer(Modifier.height(9.dp))

        // Baris versi Minecraft + pemilih instance
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 53.dp)
                .clip(FieldShape)
                .background(FieldBg)
                .border(BorderStroke(1.dp, FieldBorder), FieldShape)
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (version != null) {
                VersionIconImage(version = version, modifier = Modifier.size(35.dp))
            } else {
                Image(
                    bitmap = ImageBitmap.imageResource(R.drawable.zynz_version_icon),
                    contentDescription = null,
                    modifier = Modifier.size(35.dp).clip(RoundedCornerShape(2.dp)),
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.None,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.zynz_minecraft_version),
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 9.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.zynz_no_instance).takeIf { version == null }
                        ?: version?.getVersionName().orEmpty(),
                    color = Color(0xA8F1E7FA), fontFamily = ZynzFont, fontSize = 8.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.width(142.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 37.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x14FFFFFF))
                        .border(BorderStroke(1.dp, Color(0x29FFFFFF)), RoundedCornerShape(3.dp))
                        .clickable { if (versions.isEmpty()) toVersionManage() else menuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = version?.getVersionName() ?: stringResource(R.string.zynz_no_instance),
                            color = Color.White, fontFamily = ZynzButtonFont, fontSize = 9.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (version != null && version.isValid()) version.getVersionSummary()
                            else stringResource(R.string.zynz_create_to_start),
                            color = Color(0xA8F1E7FA), fontFamily = ZynzFont, fontSize = 7.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("⌄", color = Color(0xFFDFD2EF), fontFamily = ZynzFont, fontSize = 13.sp)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    modifier = Modifier.background(Color(0xFA191722)),
                ) {
                    Text(
                        stringResource(R.string.zynz_installed_instances),
                        color = Color(0xFFAAA2B8), fontFamily = ZynzButtonFont, fontSize = 8.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    versions.forEach { v ->
                        DropdownMenuItem(
                            text = { Text(v.getVersionName(), fontFamily = ZynzButtonFont, fontSize = 10.sp) },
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
                                color = Color(0xFFF5EDFF), fontFamily = ZynzButtonFont, fontSize = 9.sp,
                            )
                        },
                        onClick = { menuOpen = false; toVersionManage() },
                    )
                }
            }
        }
        if (isRefreshing) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))

        HeroPlayButton(
            text = stringResource(R.string.zynz_play),
            enabled = canPlay,
            onClick = { onLaunchGame(null) },
        )
        Spacer(Modifier.height(8.dp))
        // Tombol Try Rust Edition tetap ada, tetapi sekarang membuka layar pembuatan instalasi.
        OreButton(
            text = stringResource(R.string.zynz_try_rust),
            onClick = toCreateInstallation,
            modifier = Modifier.fillMaxWidth(),
            style = OreButtonStyle.Secondary,
            leading = {
                // Ikon Ferris tetap dipertahankan pada tombol Try Rust Edition.
                Image(
                    painter = painterResource(R.drawable.ic_rust_ferris),
                    contentDescription = null,
                    modifier = Modifier.height(18.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(8.dp))
            },
        )
    }

    if (serverDialog) {
        AlertDialog(
            onDismissRequest = { serverDialog = false },
            title = { Text(stringResource(R.string.zynz_select_server), fontFamily = ZynzButtonFont, fontSize = 14.sp) },
            text = {
                TextField(
                    value = address,
                    onValueChange = { address = it },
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
            },
            confirmButton = {
                Text(
                    text = stringResource(R.string.zynz_join),
                    color = if (canJoin) ZynzColors.Lime else ZynzColors.Muted.copy(alpha = 0.5f),
                    fontFamily = ZynzButtonFont, fontSize = 12.sp,
                    modifier = Modifier.clickable(enabled = canJoin, onClick = ::joinServer).padding(10.dp),
                )
            },
            dismissButton = {
                Text(
                    text = stringResource(R.string.zynz_manage),
                    color = LavenderText, fontFamily = ZynzFont, fontSize = 10.sp,
                    modifier = Modifier
                        .clickable(enabled = version != null) {
                            serverDialog = false
                            toVersionSettings()
                        }
                        .padding(10.dp),
                )
            },
        )
    }
}

/** Tombol PLAY: varian Hero sistem desain Ore UI (hijau, bayangan bawah tebal, turun saat ditekan). */
@Composable
private fun HeroPlayButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    OreButtonCore(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        style = OreButtonStyle.Hero,
        minHeight = 55.dp,
    ) { colors ->
        Icon(
            painter = painterResource(R.drawable.ic_play_arrow_filled),
            contentDescription = null,
            tint = colors.text,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            color = colors.text,
            style = oreButtonTextStyle(),
            fontSize = 17.sp,
        )
    }
}
