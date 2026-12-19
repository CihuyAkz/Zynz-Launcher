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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountType
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.auth_server.data.AuthServer
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.account.isSkinChangeAllowed
import com.movtery.zalithlauncher.game.account.wardrobe.toArmModel
import com.movtery.zalithlauncher.ui.components.PetModelView
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzColors
import com.movtery.zalithlauncher.ui.theme.ZynzFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PanelShape = RoundedCornerShape(8.dp)
private val RowShape = RoundedCornerShape(6.dp)
private val PanelBg = Color(0xB31F1D26)
private val RowBg = Color(0x0DFFFFFF)
private val ActiveBg = Color(0x2277D34C)
private val SubText = Color(0xFFB4ADBF)

/**
 * Layar Account versi Zynz, dibuat lebih tenang: satu judul, tanpa eyebrow/badge/deskripsi,
 * pratinjau skin digabung dengan akun aktif, dan aksi per akun dilipat ke satu menu.
 * Hanya lapisan tampilan: semua aksi dioper lewat lambda ke ViewModel Zalith yang sudah ada.
 */
@Composable
fun ZynzAccountScreen(
    accounts: List<Account>,
    currentAccount: Account?,
    authServers: List<AuthServer>,
    onSelect: (Account) -> Unit,
    onRefresh: (Account) -> Unit,
    onChangeSkin: (Account) -> Unit,
    onCopyUuid: (Account) -> Unit,
    onDelete: (Account) -> Unit,
    onMicrosoftLogin: () -> Unit,
    onOfflineLogin: () -> Unit,
    onAuthServerLogin: (AuthServer) -> Unit,
    onAddAuthServer: () -> Unit,
    onDeleteAuthServer: (AuthServer) -> Unit,
    modifier: Modifier = Modifier,
) {
    var addExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.zynz_account_title),
            color = Color.White, fontFamily = ZynzButtonFont, fontSize = 20.sp,
        )

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Kiri: akun aktif + pratinjau skin
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
            ) {
                ActivePanel(currentAccount, onChangeSkin)
            }
            // Kanan: daftar akun, dan form tambah akun hanya saat dibuka
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AccountsPanel(
                    accounts = accounts,
                    currentAccount = currentAccount,
                    addExpanded = addExpanded,
                    onToggleAdd = { addExpanded = !addExpanded },
                    onSelect = onSelect,
                    onRefresh = onRefresh,
                    onChangeSkin = onChangeSkin,
                    onCopyUuid = onCopyUuid,
                    onDelete = onDelete,
                )
                if (addExpanded) {
                    AddAccountPanel(
                        authServers = authServers,
                        onMicrosoftLogin = onMicrosoftLogin,
                        onOfflineLogin = onOfflineLogin,
                        onAuthServerLogin = onAuthServerLogin,
                        onAddAuthServer = onAddAuthServer,
                        onDeleteAuthServer = onDeleteAuthServer,
                    )
                }
            }
        }
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(PanelBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun ActivePanel(account: Account?, onChangeSkin: (Account) -> Unit) {
    Panel {
        // Pratinjau model pemain (skin + jubah asli dari akun terpilih)
        val refreshWardrobe by AccountsManager.refreshWardrobe.collectAsStateWithLifecycle()
        val armModel = account?.skinModelType?.toArmModel()
        val skinStamp = account?.getSkinFile()?.lastModified()
        val capeStamp = account?.getEffectiveCapeFile()?.lastModified()
        val skinBytes by produceState<ByteArray?>(null, account, refreshWardrobe, skinStamp, armModel) {
            value = withContext(Dispatchers.IO) {
                account?.getSkinFile()?.takeIf { it.exists() }?.inputStream()?.use { it.readBytes() }
            }
        }
        val capeBytes by produceState<ByteArray?>(null, account, refreshWardrobe, capeStamp) {
            value = withContext(Dispatchers.IO) {
                account?.getEffectiveCapeFile()?.takeIf { it.exists() }?.inputStream()?.use { it.readBytes() }
            }
        }
        if (account != null) {
            PetModelView(
                modifier = Modifier.fillMaxWidth().height(170.dp),
                skin = skinBytes,
                cape = capeBytes,
                arm = armModel,
                yaw = Math.toRadians(35.0).toFloat(),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.size(40.dp).clip(RowShape), contentAlignment = Alignment.Center) {
                if (account != null) {
                    PlayerFace(account = account, avatarSize = 40.dp)
                } else {
                    Text("?", color = Color.White, fontFamily = ZynzButtonFont, fontSize = 16.sp)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    account?.username ?: stringResource(R.string.zynz_account_none),
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (account != null) getAccountTypeName(account)
                    else stringResource(R.string.zynz_account_none_hint),
                    color = SubText, fontFamily = ZynzFont, fontSize = 9.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (account != null && account.isSkinChangeAllowed()) {
            LimeButton(
                stringResource(R.string.zynz_account_change_skin_btn),
                onClick = { onChangeSkin(account) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AccountsPanel(
    accounts: List<Account>,
    currentAccount: Account?,
    addExpanded: Boolean,
    onToggleAdd: () -> Unit,
    onSelect: (Account) -> Unit,
    onRefresh: (Account) -> Unit,
    onChangeSkin: (Account) -> Unit,
    onCopyUuid: (Account) -> Unit,
    onDelete: (Account) -> Unit,
) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.zynz_account_my_accounts),
                color = Color.White, fontFamily = ZynzButtonFont, fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${accounts.size}",
                color = SubText, fontFamily = ZynzButtonFont, fontSize = 10.sp,
                modifier = Modifier.padding(end = 10.dp),
            )
            LimeButton(
                stringResource(if (addExpanded) R.string.generic_close else R.string.zynz_account_add_btn),
                onClick = onToggleAdd,
            )
        }

        if (accounts.isEmpty()) {
            Text(
                stringResource(R.string.account_no_account),
                color = SubText, fontFamily = ZynzFont, fontSize = 9.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.forEach { account ->
                    AccountEntry(
                        account = account,
                        active = currentAccount?.uniqueUUID == account.uniqueUUID,
                        onSelect = { onSelect(account) },
                        onRefresh = { onRefresh(account) },
                        onChangeSkin = { onChangeSkin(account) },
                        onCopyUuid = { onCopyUuid(account) },
                        onDelete = { onDelete(account) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountEntry(
    account: Account,
    active: Boolean,
    onSelect: () -> Unit,
    onRefresh: () -> Unit,
    onChangeSkin: () -> Unit,
    onCopyUuid: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(if (active) ActiveBg else RowBg)
            .clickable(enabled = !active, onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PlayerFace(account = account, avatarSize = 32.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                account.username, color = Color(0xFFF5F1FA), fontFamily = ZynzButtonFont, fontSize = 10.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                getAccountTypeName(account), color = SubText, fontFamily = ZynzFont, fontSize = 8.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = stringResource(R.string.zynz_active),
                tint = ZynzColors.Lime,
                modifier = Modifier.size(18.dp),
            )
        }
        // Semua aksi akun dilipat ke satu menu
        Box {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.zynz_account_more),
                tint = Color(0xFFD8D2E2),
                modifier = Modifier
                    .size(28.dp)
                    .clip(RowShape)
                    .clickable { menu = true }
                    .padding(4.dp),
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.generic_refresh)) },
                    enabled = account.accountType != AccountType.LOCAL.tag,
                    onClick = { menu = false; onRefresh() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.account_wardrobe)) },
                    enabled = account.isSkinChangeAllowed(),
                    onClick = { menu = false; onChangeSkin() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.account_local_uuid_copy)) },
                    onClick = { menu = false; onCopyUuid() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.generic_delete)) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun AddAccountPanel(
    authServers: List<AuthServer>,
    onMicrosoftLogin: () -> Unit,
    onOfflineLogin: () -> Unit,
    onAuthServerLogin: (AuthServer) -> Unit,
    onAddAuthServer: () -> Unit,
    onDeleteAuthServer: (AuthServer) -> Unit,
) {
    Panel {
        Text(
            stringResource(R.string.zynz_account_add),
            color = Color.White, fontFamily = ZynzButtonFont, fontSize = 12.sp,
        )
        ProviderRow(
            logo = "M", logoColor = Color(0xFF2F7DD1),
            title = stringResource(R.string.account_type_microsoft),
            onClick = onMicrosoftLogin,
        )
        // Server autentikasi pihak ketiga (Ely.by, LittleSkin, dst. yang ditambahkan pengguna)
        authServers.forEach { server ->
            ProviderRow(
                logo = server.serverName.firstOrNull()?.uppercase() ?: "S",
                logoColor = Color(0xFF3FA66B),
                title = server.serverName,
                onClick = { onAuthServerLogin(server) },
                onDelete = { onDeleteAuthServer(server) },
            )
        }
        ProviderRow(
            logo = "O", logoColor = Color(0xFF6B6678),
            title = stringResource(R.string.account_type_local),
            onClick = onOfflineLogin,
        )
        ProviderRow(
            logo = "+", logoColor = Color(0xFF45424F),
            title = stringResource(R.string.account_add_new_server_button),
            onClick = onAddAuthServer,
        )
    }
}

@Composable
private fun ProviderRow(
    logo: String,
    logoColor: Color,
    title: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(RowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(RowShape).background(logoColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(logo, color = Color.White, fontFamily = ZynzButtonFont, fontSize = 12.sp)
        }
        Text(
            title, color = Color.White, fontFamily = ZynzButtonFont, fontSize = 10.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onDelete != null) {
            Icon(
                painter = painterResource(R.drawable.ic_delete_outlined),
                contentDescription = stringResource(R.string.generic_delete),
                tint = Color(0xFFC9B2F2),
                modifier = Modifier.size(18.dp).clickable(onClick = onDelete),
            )
        }
    }
}

@Composable
private fun LimeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Color(0xFF0B2100), fontFamily = ZynzButtonFont, fontSize = 9.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RowShape)
            .background(Brush.verticalGradient(listOf(ZynzColors.Lime, ZynzColors.LimeDark)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
