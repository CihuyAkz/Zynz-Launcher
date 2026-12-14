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

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.movtery.petlib.ArmModel
import com.movtery.petlib.PetAnimation
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.account.wardrobe.SkinModelType
import com.movtery.zalithlauncher.game.account.wardrobe.toArmModel
import com.movtery.zalithlauncher.game.account.yggdrasil.PlayerProfile
import com.movtery.zalithlauncher.ui.components.AppDialog
import com.movtery.zalithlauncher.ui.components.PetModelView
import com.movtery.zalithlauncher.ui.screens.content.elements.ChangeCape
import com.movtery.zalithlauncher.ui.screens.content.elements.ChangeSkin
import com.movtery.zalithlauncher.ui.screens.content.elements.getCapeAvatar
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAB_SKINS = 0
private const val TAB_CAPES = 1

/**
 * "Skins & Capes Studio" bergaya Ore UI.
 *
 * Skin: alur sama seperti [com.movtery.zalithlauncher.ui.screens.content.elements.ChangeSkinDialog]
 * (ditahan dulu, diterapkan saat APPLY).
 *
 * Jubah: HANYA LOKAL. Pilihan langsung disimpan sebagai override di perangkat ini lewat
 * [LocalCapeStore]; tidak ada yang diunggah ke Microsoft. Parameter jubah cloud
 * ([availableCapes], [capeState], dst.) dipertahankan agar tanda tangan sama dengan dialog asli.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ZynzSkinStudioDialog(
    account: Account,
    availableCapes: List<PlayerProfile.Cape>?,
    skinState: ChangeSkin,
    onSkinStateChange: (ChangeSkin) -> Unit,
    capeState: ChangeCape,
    onCapeStateChange: (ChangeCape) -> Unit,
    isImportingSkin: Boolean,
    onSkinPicked: (Uri) -> Unit,
    onDismissRequest: () -> Unit,
    onResetSkin: () -> Unit,
    onApplySkin: (File, SkinModelType) -> Unit,
    onApplyCape: (PlayerProfile.Cape) -> Unit,
    onFetchCapes: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(TAB_SKINS) }
    var yawDeg by remember { mutableFloatStateOf(35f) }
    // dinaikkan setiap galeri atau jubah lokal berubah
    var capeVersion by remember { mutableIntStateOf(0) }

    val gallery by produceState<List<File>>(emptyList(), capeVersion) {
        value = withContext(Dispatchers.IO) { LocalCapeStore.list() }
    }
    val activeCape by produceState<File?>(null, gallery, capeVersion) {
        value = withContext(Dispatchers.IO) { LocalCapeStore.activeIn(account, gallery) }
    }
    val hasOverride by produceState(false, capeVersion) {
        value = withContext(Dispatchers.IO) { account.hasLocalCapeFile }
    }

    val previewCape by produceState<ByteArray?>(null, capeVersion) {
        value = withContext(Dispatchers.IO) {
            account.getEffectiveCapeFile().takeIf { it.exists() }?.let { f ->
                runCatching { f.readBytes() }.getOrNull()
            }
        }
    }
    val previewSkin by produceState<ByteArray?>(null, skinState) {
        value = withContext(Dispatchers.IO) {
            when (skinState) {
                ChangeSkin.None -> account.getSkinFile().takeIf { it.exists() }?.inputStream()?.use { it.readBytes() }
                is ChangeSkin.ChangeSkinData -> runCatching {
                    skinState.cacheFile.inputStream().use { it.readBytes() }
                }.getOrNull()
                ChangeSkin.ResetSkin -> null
            }
        }
    }
    val previewArm = when (skinState) {
        ChangeSkin.None -> account.skinModelType.toArmModel()
        is ChangeSkin.ChangeSkinData -> skinState.data.getModelType().toArmModel()
        ChangeSkin.ResetSkin -> ArmModel.Classic
    }

    val skinPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let(onSkinPicked)
    }

    /** Pasang jubah galeri (null = lepas) sebagai override lokal, langsung tanpa Apply. */
    val setLocalCape: (File?) -> Unit = { file ->
        scope.launch {
            withContext(Dispatchers.IO) { LocalCapeStore.apply(account, file) }
            AccountsManager.refreshWardrobe()
            capeVersion++
        }
    }
    val capePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { LocalCapeStore.import(context, uri) } }
            result.onSuccess { file ->
                setLocalCape(file)
            }.onFailure { e ->
                val msg = if (e is LocalCapeStore.InvalidCapeException) R.string.zynz_cape_invalid else R.string.zynz_cape_import_failed
                Toast.makeText(context, context.getString(msg), Toast.LENGTH_LONG).show()
            }
        }
    }

    val canApply = skinState != ChangeSkin.None
    val armLabel = stringResource(
        if (previewArm == ArmModel.Slim) R.string.account_change_skin_arm_slim else R.string.account_change_skin_arm_wide
    )

    AppDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF161617))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.zynz_skin_studio_title),
                        color = OreColors.Text, fontFamily = ZynzButtonFont, fontSize = 18.sp,
                    )
                    Text(
                        stringResource(
                            if (tab == TAB_SKINS) R.string.zynz_skin_studio_sub_skins else R.string.zynz_skin_studio_sub_capes
                        ),
                        color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 9.sp,
                    )
                }
                OreButton(text = "X", onClick = onDismissRequest, modifier = Modifier.width(44.dp))
            }

            OreTabs(
                labels = listOf(
                    stringResource(R.string.zynz_skin_tab_skins),
                    stringResource(R.string.zynz_skin_tab_capes_count, gallery.size),
                ),
                selected = tab,
                onSelect = { tab = it },
            )

            // Body
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Kiri: pratinjau 3D
                Column(
                    modifier = Modifier.weight(0.4f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OrePanel(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        inset = true,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        PetModelView(
                            modifier = Modifier.fillMaxSize(),
                            skin = previewSkin,
                            cape = previewCape,
                            arm = previewArm,
                            yaw = Math.toRadians(yawDeg.toDouble()).toFloat() + if (tab == TAB_CAPES) Math.PI.toFloat() else 0f,
                            animation = PetAnimation.Idle,
                            gazeEnabled = false,
                        )
                        OreLabelBadge(
                            text = if (tab == TAB_SKINS) armLabel else stringResource(R.string.zynz_skin_cape_view),
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        )
                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OreButton("<", { yawDeg -= 30f }, Modifier.width(44.dp))
                            OreButton(">", { yawDeg += 30f }, Modifier.width(44.dp))
                        }
                    }
                    if (tab == TAB_SKINS) {
                        val staged = skinState as? ChangeSkin.ChangeSkinData
                        val canToggle = staged != null && staged.data !is ChangeSkin.SkinModel.Rejected
                        OreButton(
                            text = stringResource(R.string.zynz_skin_arm_model, armLabel),
                            enabled = canToggle,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (staged != null) {
                                    val next = if (staged.data.getModelType() == SkinModelType.STEVE) SkinModelType.ALEX else SkinModelType.STEVE
                                    onSkinStateChange(staged.copy(data = ChangeSkin.SkinModel.Model(next)))
                                }
                            },
                        )
                    } else {
                        OreButton(
                            text = stringResource(R.string.zynz_cape_clear_local),
                            enabled = hasOverride,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { setLocalCape(null) },
                        )
                    }
                }

                // Kanan
                Column(
                    modifier = Modifier.weight(0.6f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (tab == TAB_SKINS) {
                        SkinsPane(
                            account = account,
                            skinState = skinState,
                            isImporting = isImportingSkin,
                            onImport = { skinPicker.launch(arrayOf("image/png")) },
                            onSkinStateChange = onSkinStateChange,
                        )
                    } else {
                        CapesPane(
                            account = account,
                            gallery = gallery,
                            active = activeCape,
                            hasOverride = hasOverride,
                            onImport = { capePicker.launch(arrayOf("image/png")) },
                            onSelect = { setLocalCape(it) },
                            onDelete = { file ->
                                scope.launch {
                                    withContext(Dispatchers.IO) { LocalCapeStore.delete(account, file) }
                                    AccountsManager.refreshWardrobe()
                                    capeVersion++
                                }
                            },
                        )
                    }
                }
            }

            // Footer (Apply hanya untuk skin; jubah lokal langsung tersimpan)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OreButton(
                    text = stringResource(if (canApply) R.string.generic_cancel else R.string.generic_close),
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                )
                OreButton(
                    text = stringResource(R.string.zynz_skin_apply),
                    style = OreButtonStyle.Primary,
                    enabled = canApply,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        when (skinState) {
                            is ChangeSkin.ChangeSkinData -> onApplySkin(skinState.cacheFile, skinState.data.getModelType())
                            is ChangeSkin.ResetSkin -> onResetSkin()
                            ChangeSkin.None -> {}
                        }
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, subtitle: String, action: @Composable (() -> Unit)? = null) {
    OrePanel(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = OreColors.Text, fontFamily = ZynzButtonFont, fontSize = 11.sp)
                Text(subtitle, color = OreColors.TextMuted, fontFamily = ZynzFont, fontSize = 8.sp)
            }
            action?.invoke()
        }
    }
}

@Composable
private fun SkinsPane(
    account: Account,
    skinState: ChangeSkin,
    isImporting: Boolean,
    onImport: () -> Unit,
    onSkinStateChange: (ChangeSkin) -> Unit,
) {
    val title = when (skinState) {
        ChangeSkin.None -> stringResource(
            if (account.hasSkinFile) R.string.zynz_skin_current else R.string.zynz_skin_default
        )
        is ChangeSkin.ChangeSkinData -> stringResource(R.string.zynz_skin_staged)
        ChangeSkin.ResetSkin -> stringResource(R.string.zynz_skin_will_reset)
    }
    val subtitle = when (skinState) {
        ChangeSkin.None -> stringResource(R.string.zynz_skin_import_hint)
        else -> stringResource(R.string.zynz_skin_press_apply)
    }
    InfoCard(title, subtitle) {
        OreButton(
            text = stringResource(if (isImporting) R.string.zynz_skin_importing else R.string.zynz_skin_import_png),
            style = OreButtonStyle.Primary,
            enabled = !isImporting,
            onClick = onImport,
        )
    }

    // Kartu kedua: gaya lengan saat skin baru ditahan, atau status kosong
    if (skinState is ChangeSkin.ChangeSkinData) {
        val model = skinState.data.getModelTypeNullable()
        val locked = skinState.data is ChangeSkin.SkinModel.Rejected
        OrePanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.account_change_skin_arm_style),
                    color = OreColors.Text, fontFamily = ZynzButtonFont, fontSize = 11.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OreButton(
                        text = stringResource(R.string.account_change_skin_arm_wide),
                        style = if (model == SkinModelType.STEVE) OreButtonStyle.Primary else OreButtonStyle.Secondary,
                        enabled = !locked,
                        modifier = Modifier.weight(1f),
                        onClick = { onSkinStateChange(skinState.copy(data = ChangeSkin.SkinModel.Model(SkinModelType.STEVE))) },
                    )
                    OreButton(
                        text = stringResource(R.string.account_change_skin_arm_slim),
                        style = if (model == SkinModelType.ALEX) OreButtonStyle.Primary else OreButtonStyle.Secondary,
                        enabled = !locked,
                        modifier = Modifier.weight(1f),
                        onClick = { onSkinStateChange(skinState.copy(data = ChangeSkin.SkinModel.Model(SkinModelType.ALEX))) },
                    )
                }
            }
        }
    } else {
        InfoCard(
            title = stringResource(R.string.zynz_skin_nothing_staged),
            subtitle = stringResource(R.string.zynz_skin_nothing_staged_hint),
        )
    }

    if (skinState != ChangeSkin.None) {
        OreButton(
            text = stringResource(R.string.zynz_skin_undo),
            modifier = Modifier.fillMaxWidth(),
            onClick = { onSkinStateChange(ChangeSkin.None) },
        )
    }
    // Reset hanya tersedia untuk akun offline yang punya skin lokal (sama seperti dialog asli)
    if (account.isLocalAccount() && account.hasSkinFile && skinState != ChangeSkin.ResetSkin) {
        OreButton(
            text = stringResource(R.string.zynz_skin_reset_default),
            modifier = Modifier.fillMaxWidth(),
            onClick = { onSkinStateChange(ChangeSkin.ResetSkin) },
        )
    }
}

@Composable
private fun CapesPane(
    account: Account,
    gallery: List<File>,
    active: File?,
    hasOverride: Boolean,
    onImport: () -> Unit,
    onSelect: (File) -> Unit,
    onDelete: (File) -> Unit,
) {
    // Kartu status: jubah lokal yang aktif
    val title = when {
        active != null -> LocalCapeStore.displayName(active)
        hasOverride -> stringResource(R.string.zynz_cape_unnamed)
        else -> stringResource(R.string.zynz_cape_no_override)
    }
    InfoCard(
        title = title,
        subtitle = stringResource(R.string.zynz_cape_import_hint),
    ) {
        OreButton(
            text = stringResource(R.string.zynz_skin_import_png),
            style = OreButtonStyle.Primary,
            onClick = onImport,
        )
    }

    if (gallery.isEmpty()) {
        InfoCard(
            title = stringResource(R.string.zynz_cape_empty),
            subtitle = stringResource(R.string.zynz_cape_empty_hint),
        )
    } else {
        // Grid 3 kolom (galeri kecil, jadi tidak perlu LazyGrid di dalam scroll)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            gallery.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { file ->
                        CapeTile(
                            file = file,
                            selected = file == active,
                            onClick = { onSelect(file) },
                            onDelete = { onDelete(file) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }

    // Catatan cakupan: apa yang benar-benar terpengaruh
    InfoCard(
        title = stringResource(R.string.zynz_cape_local_only),
        subtitle = stringResource(
            if (account.isLocalAccount()) R.string.zynz_cape_scope_offline else R.string.zynz_cape_scope_online
        ),
    )
}

@Composable
private fun CapeTile(
    file: File,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val avatar by produceState<ImageBitmap?>(null, file, density) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeFile(file.absolutePath)?.let { bmp ->
                    getCapeAvatar(cape = bmp, size = 44.dp, density = density).asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .oreBevel(
                fill = if (selected) OreColors.Green else OreColors.Panel,
                light = if (selected) OreColors.GreenLight else OreColors.PanelLight,
                dark = if (selected) OreColors.GreenDark else OreColors.Outline,
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(modifier = Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                val bmp = avatar
                if (bmp != null) {
                    val w = with(density) { bmp.width.toDp() }
                    val h = with(density) { bmp.height.toDp() }
                    Image(
                        bitmap = bmp, contentDescription = null,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.width(w).height(h),
                    )
                } else {
                    Text("-", color = OreColors.TextMuted, fontFamily = ZynzButtonFont, fontSize = 16.sp)
                }
            }
            Text(
                LocalCapeStore.displayName(file), color = OreColors.Text, fontFamily = ZynzFont, fontSize = 8.sp,
                textAlign = TextAlign.Center, maxLines = 2,
            )
        }
        Text(
            "X",
            color = OreColors.TextMuted, fontFamily = ZynzButtonFont, fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clickable(onClick = onDelete)
                .padding(2.dp),
        )
    }
}
