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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.ui.screens.content.home.version.VersionCardDir
import com.movtery.zalithlauncher.ui.screens.content.home.version.VersionCardManager
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzColors
import com.movtery.zalithlauncher.ui.theme.ZynzFont
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.string.getMessageOrToString
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import kotlinx.coroutines.flow.map

private const val TAG = "ZynzVersionCard"

/**
 * Kartu instalasi gaya Zynz (`.install-card` pada HTML).
 * Parameter dan perilakunya sama dengan `VersionItemLayout` asli, hanya tampilannya yang berbeda:
 * latar gelap, kartu terpilih diberi garis lime, badge ACTIVE, dan chip meta versi/loader.
 */
@Composable
fun ZynzVersionCard(
    version: Version,
    selected: Boolean,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit,
    modifier: Modifier = Modifier,
    onSelected: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onRenameClick: () -> Unit = {},
    onCopyClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onPinned: () -> Unit = {},
) {
    val shape = RoundedCornerShape(5.dp)
    val isValid = remember(version) { version.isValid() }
    val versionName = remember(version) { version.getVersionName() }
    val versionInfo = remember(version) { version.getVersionInfo() }
    val summary = remember(version) {
        if (isValid && version.isSummaryValid()) version.getVersionSummary() else null
    }

    val background = if (selected) {
        Brush.horizontalGradient(
            0f to Color(0x383A682B),
            0.48f to Color(0xFF202027),
            1f to Color(0xFF202027),
        )
    } else {
        Brush.horizontalGradient(listOf(Color(0xD4101117), Color(0xD4101117)))
    }
    val borderColor = if (selected) ZynzColors.Lime.copy(alpha = 0.78f) else Color(0x1FFFFFFF)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(background)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(enabled = !selected, onClick = onSelected)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(BorderStroke(1.dp, Color(0x21FFFFFF)), RoundedCornerShape(3.dp)),
        ) {
            VersionIconImage(version = version, modifier = Modifier.size(40.dp))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = versionName,
                    color = Color(0xFFF4F1F5),
                    fontFamily = ZynzFont,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (selected) {
                    Text(
                        text = stringResource(R.string.zynz_active),
                        color = Color(0xFFA6E887),
                        fontFamily = ZynzButtonFont,
                        fontSize = 8.sp,
                        modifier = Modifier
                            .border(BorderStroke(1.dp, Color(0x4D7DCD59)), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            if (summary != null) {
                Text(
                    text = summary,
                    color = Color(0xFFBDB9C6),
                    fontFamily = ZynzFont,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!isValid) {
                    ZynzMetaChip(stringResource(R.string.versions_manage_invalid), error = true)
                } else {
                    versionInfo?.let { info ->
                        ZynzMetaChip(info.minecraftVersion)
                        info.loaderInfos.forEach { loaderInfo ->
                            ZynzMetaChip("${loaderInfo.loader.displayName} ${loaderInfo.version}")
                        }
                    }
                }
            }
        }

        // Pin
        IconButton(
            onClick = {
                val currentValue = version.pinnedState
                runCatching {
                    version.setPinnedAndSave(!currentValue)
                }.onFailure { e ->
                    Logger.error(TAG, "Failed to save version config!", e)
                    submitError(
                        ErrorViewModel.ThrowableMessage(
                            title = androidText(R.string.versions_config_failed_to_save),
                            message = androidText(e.getMessageOrToString())
                        )
                    )
                }.onSuccess {
                    onPinned()
                }
            },
            enabled = isValid,
            modifier = Modifier.size(34.dp),
        ) {
            val pinned = version.pinnedState
            Icon(
                modifier = Modifier.size(20.dp).rotate(45f),
                painter = painterResource(if (pinned) R.drawable.ic_pinned_filled else R.drawable.ic_pinned_outlined),
                tint = if (pinned) ZynzColors.Lime else Color(0xFFD1CCD8),
                contentDescription = stringResource(R.string.versions_manage_pin),
            )
        }

        // Pengaturan
        IconButton(onClick = onSettingsClick, enabled = isValid, modifier = Modifier.size(34.dp)) {
            Icon(
                modifier = Modifier.size(20.dp),
                painter = painterResource(R.drawable.ic_settings_filled),
                tint = Color(0xFFD1CCD8),
                contentDescription = stringResource(R.string.versions_manage_settings),
            )
        }

        // Menu lainnya
        var menuExpanded by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { menuExpanded = !menuExpanded }, modifier = Modifier.size(34.dp)) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    painter = painterResource(R.drawable.ic_more_horiz),
                    tint = Color(0xFFD1CCD8),
                    contentDescription = stringResource(R.string.generic_more),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                shape = RoundedCornerShape(5.dp),
                onDismissRequest = { menuExpanded = false },
            ) {
                ZynzMenuItem(R.string.generic_rename, R.drawable.ic_edit_filled) {
                    onRenameClick(); menuExpanded = false
                }
                ZynzMenuItem(R.string.generic_copy, R.drawable.ic_file_copy_filled) {
                    onCopyClick(); menuExpanded = false
                }
                ZynzMenuItem(R.string.versions_export, R.drawable.ic_folder_zip_filled) {
                    onExportClick(); menuExpanded = false
                }
                val cardExists by remember(version) {
                    VersionCardManager.cards.map { states ->
                        states.any {
                            it.record.versionName == version.getVersionName() &&
                                    it.record.dir == VersionCardDir.fromGameHome(version.getGameHome())
                        }
                    }
                }.collectAsStateWithLifecycle(
                    VersionCardManager.hasCard(version.getVersionName(), version.getGameHome())
                )
                ZynzMenuItem(
                    R.string.home_add_version_card, R.drawable.ic_add_box_filled,
                    enabled = isValid && !cardExists,
                ) {
                    VersionCardManager.addCard(version); menuExpanded = false
                }
                ZynzMenuItem(R.string.generic_delete, R.drawable.ic_delete_filled) {
                    onDeleteClick(); menuExpanded = false
                }
            }
        }
    }
}

@Composable
private fun ZynzMenuItem(
    textRes: Int,
    iconRes: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(textRes), fontFamily = ZynzFont, fontSize = 12.sp) },
        leadingIcon = {
            Icon(
                modifier = Modifier.size(18.dp),
                painter = painterResource(iconRes),
                contentDescription = stringResource(textRes),
            )
        },
        enabled = enabled,
        onClick = onClick,
    )
}

/** Chip kecil `.install-card-meta span`. */
@Composable
private fun ZynzMetaChip(text: String, error: Boolean = false) {
    Text(
        text = text,
        color = if (error) Color(0xFFFFB4AB) else Color(0xFF9A95A3),
        fontFamily = ZynzButtonFont,
        fontSize = 8.sp,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (error) Color(0x33FF5449) else Color(0x0DFFFFFF))
            .padding(horizontal = 5.dp, vertical = 3.dp),
    )
}

/** State kosong gaya Zynz (`.instance-empty-state`). */
@Composable
fun ZynzEmptyInstallations(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xD4101117))
            .border(BorderStroke(1.dp, Color(0x1FFFFFFF)), shape)
            .padding(horizontal = 14.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.zynz_no_installations),
            color = ZynzColors.Muted,
            fontFamily = ZynzFont,
            fontSize = 11.sp,
        )
    }
}

/** Catatan kaki daftar instalasi (`.install-footnote`). */
@Composable
fun ZynzInstallFootnote(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("ⓘ", color = Color(0xFF9BDC78), fontSize = 12.sp)
        Text(
            text = stringResource(R.string.zynz_install_footnote),
            color = Color(0xFF8F8B98),
            fontFamily = ZynzFont,
            fontSize = 9.sp,
        )
    }
}
