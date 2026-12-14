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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

private val CardShape = RoundedCornerShape(6.dp)
private val SmallShape = RoundedCornerShape(3.dp)
private val CardBg = Color(0xD427252F)
private val CardBorder = BorderStroke(1.dp, Color(0x1CFFFFFF))

/**
 * Layar Account versi Zynz (profiles-screen pada HTML). Hanya lapisan tampilan:
 * semua aksi dioper lewat lambda ke ViewModel Zalith yang sudah ada.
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // page-top
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.zynz_account_eyebrow),
                color = ZynzColors.Lime, fontFamily = ZynzButtonFont, fontSize = 10.sp,
            )
            Text(
                stringResource(R.string.zynz_account_title),
                color = Color.White, fontFamily = ZynzButtonFont, fontSize = 22.sp,
            )
            Text(
                stringResource(R.string.zynz_account_desc),
                color = ZynzColors.Muted, fontFamily = ZynzFont, fontSize = 10.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Kolom kiri: ACTIVE ACCOUNT + ADD ACCOUNT
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActiveAccountCard(currentAccount)
                AddAccountCard(
                    authServers = authServers,
                    onMicrosoftLogin = onMicrosoftLogin,
                    onOfflineLogin = onOfflineLogin,
                    onAuthServerLogin = onAuthServerLogin,
                    onAddAuthServer = onAddAuthServer,
                    onDeleteAuthServer = onDeleteAuthServer,
                )
            }
            // Kolom kanan: MY ACCOUNTS + SKIN
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MyAccountsCard(
                    accounts = accounts,
                    currentAccount = currentAccount,
                    onSelect = onSelect,
                    onRefresh = onRefresh,
                    onChangeSkin = onChangeSkin,
                    onCopyUuid = onCopyUuid,
                    onDelete = onDelete,
                )
                SkinCard(currentAccount, onChangeSkin)
            }
        }
    }
}

@Composable
private fun ZynzCard(
    eyebrow: String,
    title: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardBg)
            .border(CardBorder, CardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(eyebrow, color = Color(0xFFA99ABF), fontFamily = ZynzButtonFont, fontSize = 8.sp)
                Text(title, color = Color(0xFFF4F1F8), fontFamily = ZynzButtonFont, fontSize = 13.sp)
            }
            if (badge != null) ZynzBadge(badge)
        }
        content()
    }
}

@Composable
private fun ZynzBadge(text: String, color: Color = ZynzColors.Muted) {
    Text(
        text,
        color = color,
        fontFamily = ZynzButtonFont,
        fontSize = 8.sp,
        modifier = Modifier
            .border(BorderStroke(1.dp, Color(0x21FFFFFF)), SmallShape)
            .padding(horizontal = 7.dp, vertical = 5.dp),
    )
}

@Composable
private fun ActiveAccountCard(account: Account?) {
    ZynzCard(
        eyebrow = stringResource(R.string.zynz_account_current_session),
        title = stringResource(R.string.zynz_account_active),
        badge = stringResource(
            if (account == null) R.string.zynz_account_not_signed_in else R.string.zynz_account_signed_in
        ),
    ) {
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
                modifier = Modifier.fillMaxWidth().height(150.dp),
                skin = skinBytes,
                cape = capeBytes,
                arm = armModel,
                yaw = Math.toRadians(35.0).toFloat(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0x0AFFFFFF))
                .border(BorderStroke(1.dp, Color(0x14FFFFFF)), RoundedCornerShape(5.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(SmallShape)
                    .border(BorderStroke(1.dp, Color(0x29FFFFFF)), SmallShape),
                contentAlignment = Alignment.Center,
            ) {
                if (account != null) {
                    PlayerFace(account = account, avatarSize = 48.dp)
                } else {
                    Text("?", color = Color.White, fontFamily = ZynzButtonFont, fontSize = 18.sp)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    account?.username ?: stringResource(R.string.zynz_account_none),
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (account != null) getAccountTypeName(account)
                    else stringResource(R.string.zynz_account_none_hint),
                    color = Color(0xFFB8B2C2), fontFamily = ZynzFont, fontSize = 9.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AddAccountCard(
    authServers: List<AuthServer>,
    onMicrosoftLogin: () -> Unit,
    onOfflineLogin: () -> Unit,
    onAuthServerLogin: (AuthServer) -> Unit,
    onAddAuthServer: () -> Unit,
    onDeleteAuthServer: (AuthServer) -> Unit,
) {
    ZynzCard(
        eyebrow = stringResource(R.string.zynz_account_signin_methods),
        title = stringResource(R.string.zynz_account_add),
        badge = stringResource(R.string.zynz_account_native_auth),
    ) {
        Text(
            stringResource(R.string.zynz_account_add_desc),
            color = Color(0xFFBCB5C6), fontFamily = ZynzFont, fontSize = 9.sp,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProviderButton(
                logo = "M", logoColor = Color(0xFF2F7DD1),
                title = stringResource(R.string.account_type_microsoft),
                subtitle = stringResource(R.string.zynz_account_microsoft_desc),
                onClick = onMicrosoftLogin,
            )
            // Server autentikasi pihak ketiga (Ely.by, LittleSkin, dst. yang ditambahkan pengguna)
            authServers.forEach { server ->
                ProviderButton(
                    logo = server.serverName.firstOrNull()?.uppercase() ?: "S",
                    logoColor = Color(0xFF3FA66B),
                    title = server.serverName,
                    subtitle = stringResource(R.string.zynz_account_authserver_desc),
                    onClick = { onAuthServerLogin(server) },
                    onLongAction = { onDeleteAuthServer(server) },
                )
            }
            ProviderButton(
                logo = "＋", logoColor = Color(0xFF5B5864),
                title = stringResource(R.string.account_add_new_server_button),
                subtitle = stringResource(R.string.zynz_account_add_server_desc),
                onClick = onAddAuthServer,
            )
        }
        // Offline box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0x0DFFFFFF))
                .border(BorderStroke(1.dp, Color(0x14FFFFFF)), RoundedCornerShape(5.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.account_type_local),
                    color = Color(0xFFF5F1FA), fontFamily = ZynzButtonFont, fontSize = 9.sp,
                )
                Text(
                    stringResource(R.string.zynz_account_offline_desc),
                    color = Color(0xFFB8B1C3), fontFamily = ZynzFont, fontSize = 8.sp,
                )
            }
            LimeButton(stringResource(R.string.zynz_account_add_btn), onOfflineLogin)
        }
    }
}

@Composable
private fun ProviderButton(
    logo: String,
    logoColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0x0FFFFFFF))
            .border(BorderStroke(1.dp, Color(0x1AFFFFFF)), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(30.dp).clip(SmallShape).background(logoColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(logo, color = Color.White, fontFamily = ZynzButtonFont, fontSize = 13.sp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                title, color = Color.White, fontFamily = ZynzButtonFont, fontSize = 10.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle, color = Color(0xFFB6AFC1), fontFamily = ZynzFont, fontSize = 8.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (onLongAction != null) {
            Icon(
                painter = painterResource(R.drawable.ic_delete_outlined),
                contentDescription = stringResource(R.string.generic_delete),
                tint = Color(0xFFC9B2F2),
                modifier = Modifier.size(18.dp).clickable(onClick = onLongAction),
            )
        }
        Text(
            stringResource(R.string.zynz_account_sign_in),
            color = ZynzColors.Lime, fontFamily = ZynzButtonFont, fontSize = 8.sp,
        )
    }
}

@Composable
private fun LimeButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = Color(0xFF0B2100), fontFamily = ZynzButtonFont, fontSize = 9.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clip(SmallShape)
            .background(Brush.verticalGradient(listOf(ZynzColors.Lime, ZynzColors.LimeDark)))
            .border(BorderStroke(1.dp, Color(0x66000000)), SmallShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun MyAccountsCard(
    accounts: List<Account>,
    currentAccount: Account?,
    onSelect: (Account) -> Unit,
    onRefresh: (Account) -> Unit,
    onChangeSkin: (Account) -> Unit,
    onCopyUuid: (Account) -> Unit,
    onDelete: (Account) -> Unit,
) {
    ZynzCard(
        eyebrow = stringResource(R.string.zynz_account_saved),
        title = stringResource(R.string.zynz_account_my_accounts),
        badge = stringResource(R.string.zynz_account_count, accounts.size),
    ) {
        if (accounts.isEmpty()) {
            Text(
                stringResource(R.string.account_no_account),
                color = Color(0xFFB6AFC1), fontFamily = ZynzFont, fontSize = 9.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, Color(0x24FFFFFF)), RoundedCornerShape(4.dp))
                    .padding(vertical = 15.dp, horizontal = 10.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                accounts.forEach { account ->
                    val active = currentAccount?.uniqueUUID == account.uniqueUUID
                    AccountEntry(
                        account = account,
                        active = active,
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
    val shape = RoundedCornerShape(5.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) Color(0x2677D34C) else Color(0x0AFFFFFF))
            .border(BorderStroke(if (active) 2.dp else 1.dp, if (active) ZynzColors.Lime else Color(0x17FFFFFF)), shape)
            .clickable(enabled = !active, onClick = onSelect)
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        PlayerFace(account = account, avatarSize = 34.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                account.username, color = Color(0xFFF5F1FA), fontFamily = ZynzButtonFont, fontSize = 10.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                getAccountTypeName(account), color = Color(0xFFB4ADBF), fontFamily = ZynzFont, fontSize = 8.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) ZynzBadge(stringResource(R.string.zynz_active), ZynzColors.Lime)
        EntryIcon(R.drawable.ic_refresh, R.string.generic_refresh,
            enabled = account.accountType != AccountType.LOCAL.tag, onClick = onRefresh)
        EntryIcon(R.drawable.ic_checkroom, R.string.account_wardrobe,
            enabled = account.isSkinChangeAllowed(), onClick = onChangeSkin)
        EntryIcon(R.drawable.ic_copy_all_outlined, R.string.account_local_uuid_copy, onClick = onCopyUuid)
        EntryIcon(R.drawable.ic_delete_outlined, R.string.generic_delete, onClick = onDelete)
    }
}

@Composable
private fun EntryIcon(drawable: Int, desc: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Icon(
        painter = painterResource(drawable),
        contentDescription = stringResource(desc),
        tint = if (enabled) Color(0xFFD8D2E2) else Color(0x55D8D2E2),
        modifier = Modifier
            .size(26.dp)
            .clip(SmallShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp),
    )
}

@Composable
private fun SkinCard(account: Account?, onChangeSkin: (Account) -> Unit) {
    val canChange = account != null && account.isSkinChangeAllowed()
    ZynzCard(
        eyebrow = stringResource(R.string.zynz_account_customization),
        title = stringResource(R.string.zynz_account_skin),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(SmallShape)
                    .background(Color(0x14FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                if (account != null) PlayerFace(account = account, avatarSize = 32.dp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.zynz_account_change_skin),
                    color = Color.White, fontFamily = ZynzButtonFont, fontSize = 10.sp,
                )
                Text(
                    stringResource(
                        if (canChange) R.string.zynz_account_skin_desc else R.string.zynz_account_skin_unavailable
                    ),
                    color = Color(0xFFB6AFC1), fontFamily = ZynzFont, fontSize = 8.sp,
                )
            }
            if (canChange) {
                LimeButton(stringResource(R.string.zynz_account_change_skin_btn)) { onChangeSkin(account!!) }
            }
        }
    }
}
