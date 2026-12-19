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
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricAPIVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.legacyfabric.LegacyFabricAPIVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.legacyfabric.LegacyFabricVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.quilt.QuiltAPIVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.quilt.QuiltVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.forge.ForgeVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.neoforge.NeoForgeVersions
import com.movtery.zalithlauncher.game.addons.modloader.optifine.OptiFineVersions
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.horizon.RustEdition
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersion
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersions
import com.movtery.zalithlauncher.ui.screens.content.download.game.rememberLoaderVerSupports
import com.movtery.zalithlauncher.ui.screens.content.elements.isFilenameInvalid
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont
import kotlinx.coroutines.CancellationException

private val Panel = Color(0xF21D1C25)
private val Field = Color(0xE6272531)
private val Line = Color(0x21FFFFFF)
private val Soft = Color(0xFFAAA6B4)
private val Dim = Color(0xFF9692A0)
private val LimeC = Color(0xFFA8DB86)
private val LimeDark = Color(0xFF4C9137)
private val ErrorC = Color(0xFFE88A8A)

private enum class ZLoader { Vanilla, Fabric, Forge, NeoForge, Quilt, OptiFine }

/** Hasil pencarian build loader terbaru untuk pasangan (versi, loader). */
private sealed interface Resolved {
    data object Loading : Resolved
    /** @param label nama build, @param name potongan nama otomatis, @param build pembuat info unduhan */
    class Ready(val label: String, val suffix: String, val build: (String) -> GameDownloadInfo) : Resolved
    data object NotFound : Resolved
    data object Failed : Resolved
}

/**
 * Dialog "CREATE NEW INSTALLATION" ala HTML Zynz: satu halaman berisi nama, versi Minecraft,
 * grid mod loader. Loader memakai build TERBARU (item pertama dari daftar yang sama dengan
 * layar bertahap bawaan Zalith). [onCreate] memakai jalur instalasi yang sama dengan bawaan.
 */
@Composable
fun ZynzCreateInstallationModal(
    onCreate: (GameDownloadInfo) -> Unit,
    /** Dipanggil dengan nama instance bila mesin "Rust Edition" dipilih (tanpa unduhan versi/loader Java). */
    onCreateEdition: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val allVersions by MinecraftVersions.allVersions.collectAsStateWithLifecycle()
    var loadFailed by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }
    LaunchedEffect(reloadKey) {
        loadFailed = false
        try {
            MinecraftVersions.refreshVersions(reloadKey > 0)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            loadFailed = true
        }
    }

    var selected by remember { mutableStateOf<MinecraftVersion?>(null) }
    LaunchedEffect(allVersions) {
        if (selected == null) {
            selected = allVersions.filter { it.type == MinecraftVersion.Type.Release }.maxOrNull()
        }
    }

    var loader by remember { mutableStateOf(ZLoader.Vanilla) }
    // Mesin instance: false = Java biasa (JVM), true = Rust Edition (mesin Rust)
    var edition by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var allTab by remember { mutableStateOf(false) }

    val mc = selected?.version?.id ?: ""
    val supports = rememberLoaderVerSupports(mc)

    fun supported(l: ZLoader) = when (l) {
        ZLoader.NeoForge -> supports.isNeoForgeSupports
        ZLoader.Quilt -> supports.isQuiltSupports
        else -> true
    }
    //版本变化后，若当前加载器不再支持，则回到原版
    LaunchedEffect(mc) { if (!supported(loader)) loader = ZLoader.Vanilla }

    var resolved by remember { mutableStateOf<Resolved>(Resolved.Loading) }
    LaunchedEffect(mc, loader) {
        if (mc.isEmpty()) return@LaunchedEffect
        if (loader == ZLoader.Vanilla) {
            resolved = Resolved.Ready("Vanilla $mc", "") { name -> GameDownloadInfo(mc, name) }
            return@LaunchedEffect
        }
        resolved = Resolved.Loading
        resolved = try {
            when (loader) {
                ZLoader.Forge -> ForgeVersions.fetchForgeList(mc)?.firstOrNull()?.let { v ->
                    Resolved.Ready("Forge ${v.versionName}", "${ModLoader.FORGE.displayName} ${v.versionName}") { n ->
                        GameDownloadInfo(mc, n, forge = v)
                    }
                }
                ZLoader.OptiFine -> OptiFineVersions.fetchOptiFineList(gameVersion = mc)?.firstOrNull()?.let { v ->
                    Resolved.Ready("OptiFine ${v.realVersion}", "${ModLoader.OPTIFINE.displayName} ${v.realVersion}") { n ->
                        GameDownloadInfo(mc, n, optifine = v)
                    }
                }
                ZLoader.NeoForge -> NeoForgeVersions.fetchNeoForgeList(gameVersion = mc)?.firstOrNull()?.let { v ->
                    Resolved.Ready("NeoForge ${v.versionName}", "${ModLoader.NEOFORGE.displayName} ${v.versionName}") { n ->
                        GameDownloadInfo(mc, n, neoforge = v)
                    }
                }
                ZLoader.Fabric -> if (supports.isFabricSupports) {
                    FabricVersions.fetchFabricLoaderList(mc)?.firstOrNull()?.let { v ->
                        val api = FabricAPIVersions.fetchVersionList(mc)?.firstOrNull()
                        Resolved.Ready("Fabric ${v.version}", "${ModLoader.FABRIC.displayName} ${v.version}") { n ->
                            GameDownloadInfo(mc, n, fabric = v, fabricAPI = api)
                        }
                    }
                } else {
                    LegacyFabricVersions.fetchFabricLoaderList(mc)?.firstOrNull()?.let { v ->
                        val api = LegacyFabricAPIVersions.fetchVersionList(mc)?.firstOrNull()
                        Resolved.Ready("Legacy Fabric ${v.version}", "${ModLoader.LEGACY_FABRIC.displayName} ${v.version}") { n ->
                            GameDownloadInfo(mc, n, legacyFabric = v, legacyFabricAPI = api)
                        }
                    }
                }
                ZLoader.Quilt -> QuiltVersions.fetchQuiltLoaderList(mc)?.firstOrNull()?.let { v ->
                    val api = QuiltAPIVersions.fetchVersionList(mc)?.firstOrNull()
                    Resolved.Ready("Quilt ${v.version}", "${ModLoader.QUILT.displayName} ${v.version}") { n ->
                        GameDownloadInfo(mc, n, quilt = v, quiltAPI = api)
                    }
                }
                ZLoader.Vanilla -> null
            } ?: Resolved.NotFound
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            Resolved.Failed
        }
    }

    var name by remember { mutableStateOf("") }
    var editedByUser by remember { mutableStateOf(false) }
    val suffix = (resolved as? Resolved.Ready)?.suffix ?: ""
    LaunchedEffect(mc, suffix, loader, edition) {
        if (editedByUser) return@LaunchedEffect
        if (edition) {
            name = "Rust Edition ${RustEdition.MINECRAFT_VERSION}"
        } else if (mc.isNotEmpty()) {
            name = if (suffix.isEmpty()) mc else "$mc $suffix"
        }
    }

    val emptyError = stringResource(R.string.generic_cannot_empty)
    val existsError = stringResource(R.string.versions_manage_install_exists)
    val invalid = isFilenameInvalid(name)
    val exists = remember(name) { name.isNotEmpty() && VersionsManager.isVersionExists(name, true) }
    val nameError = when {
        name.isEmpty() -> emptyError
        invalid != null -> invalid
        exists -> existsError
        else -> null
    }
    val ready = resolved as? Resolved.Ready
    val canCreate = nameError == null && (edition || (selected != null && ready != null))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99000000)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Panel)
                .border(BorderStroke(1.dp, Line), RoundedCornerShape(5.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ZT(stringResource(R.string.zynz_new_title), LimeC, 13.sp, button = true)

            Label(stringResource(R.string.zynz_new_engine))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(false to R.string.zynz_new_engine_java, true to R.string.zynz_new_engine_edition).forEach { (isEdition, label) ->
                    val on = edition == isEdition
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (on) Color(0x33A8DB86) else Field)
                            .border(BorderStroke(1.dp, if (on) LimeC else Line), RoundedCornerShape(4.dp))
                            .clickable { edition = isEdition }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isEdition) {
                                Image(
                                    painter = painterResource(R.drawable.ic_rust_ferris),
                                    contentDescription = null,
                                    modifier = Modifier.height(14.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                            ZT(stringResource(label), if (on) LimeC else Color.White, 10.sp)
                        }
                    }
                }
            }

            Label(stringResource(R.string.zynz_new_name))
            BasicTextField(
                value = name,
                onValueChange = { name = it; editedByUser = true },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontFamily = ZynzFont, fontSize = 11.sp),
                cursorBrush = SolidColor(LimeC),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Field)
                    .border(BorderStroke(1.dp, if (nameError != null) ErrorC else Line), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
            if (nameError != null) ZT(nameError, ErrorC, 9.sp)

            if (!edition) {
                Label(stringResource(R.string.zynz_new_version))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Field)
                        .border(BorderStroke(1.dp, if (pickerOpen) LimeC else Line), RoundedCornerShape(4.dp))
                        .clickable { pickerOpen = !pickerOpen }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ZT(
                        text = if (loadFailed) stringResource(R.string.zynz_new_versions_failed)
                        else selected?.version?.id ?: stringResource(R.string.zynz_new_versions_loading),
                        color = Color.White, size = 11.sp, modifier = Modifier.weight(1f),
                    )
                    ZT(if (pickerOpen) "▲" else "▼", Dim, 9.sp)
                }

                if (pickerOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .border(BorderStroke(1.dp, Line), RoundedCornerShape(4.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontFamily = ZynzFont, fontSize = 11.sp),
                            cursorBrush = SolidColor(LimeC),
                            decorationBox = { inner ->
                                Box {
                                    if (query.isEmpty()) ZT(stringResource(R.string.zynz_new_search), Dim, 11.sp)
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Field)
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill(stringResource(R.string.zynz_new_tab_releases), !allTab) { allTab = false }
                            Pill(stringResource(R.string.zynz_new_tab_all), allTab) { allTab = true }
                        }
                        val shown = remember(allVersions, query, allTab) {
                            allVersions.filter { v ->
                                (allTab || v.type == MinecraftVersion.Type.Release) &&
                                        v.version.id.contains(query.trim(), ignoreCase = true)
                            }
                        }
                        if (shown.isEmpty()) {
                            ZT(stringResource(R.string.zynz_new_no_match), Dim, 10.sp)
                        } else {
                            LazyColumn(modifier = Modifier.height(200.dp)) {
                                items(shown, key = { it.version.id }) { v ->
                                    val on = v.version.id == mc
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (on) Color(0x33A8DB86) else Color.Transparent)
                                            .clickable {
                                                selected = v
                                                pickerOpen = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                    ) {
                                        ZT(v.version.id, if (on) LimeC else Color.White, 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Label(stringResource(R.string.zynz_new_loader))
                val rows = ZLoader.entries.chunked(3)
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { l ->
                            val enabled = supported(l)
                            val on = l == loader
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (on) Color(0x33A8DB86) else Field)
                                    .border(BorderStroke(1.dp, if (on) LimeC else Line), RoundedCornerShape(4.dp))
                                    .clickable(enabled = enabled) { loader = l }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                ZT(
                                    text = if (l == ZLoader.Vanilla) stringResource(R.string.zynz_new_vanilla) else loaderTitle(l),
                                    color = when { !enabled -> Color(0xFF6E6A78); on -> LimeC; else -> Color.White },
                                    size = 10.sp,
                                )
                            }
                        }
                    }
                }

                //反馈信息行
                val feedbackText: String
                val feedbackColor: Color
                when {
                    selected == null -> { feedbackText = ""; feedbackColor = Dim }
                    resolved is Resolved.Loading -> {
                        feedbackText = stringResource(R.string.zynz_new_fb_loading, loaderTitle(loader)); feedbackColor = Dim
                    }
                    resolved is Resolved.NotFound -> {
                        feedbackText = stringResource(R.string.zynz_new_fb_none, loaderTitle(loader), mc); feedbackColor = ErrorC
                    }
                    resolved is Resolved.Failed -> {
                        feedbackText = stringResource(R.string.zynz_new_fb_failed, loaderTitle(loader)); feedbackColor = ErrorC
                    }
                    else -> {
                        feedbackText = stringResource(R.string.zynz_new_fb_ready, ready?.label ?: ""); feedbackColor = Soft
                    }
                }
                if (feedbackText.isNotEmpty()) ZT(feedbackText, feedbackColor, 9.sp)
            } else {
                ZT(stringResource(R.string.zynz_new_edition_note, RustEdition.MINECRAFT_VERSION), Dim, 9.sp)
                val uriHandler = LocalUriHandler.current
                ZT(
                    stringResource(R.string.zynz_rust_based_on), Dim, 9.sp,
                    modifier = Modifier.clickable { uriHandler.openUri("https://github.com/sunrise-org/sunrise") },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .border(BorderStroke(1.dp, Line), RoundedCornerShape(4.dp))
                        .clickable {
                            //重置表单
                            editedByUser = false
                            loader = ZLoader.Vanilla
                            edition = false
                            query = ""
                            pickerOpen = false
                            selected = allVersions.filter { it.type == MinecraftVersion.Type.Release }.maxOrNull()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) { ZT(stringResource(R.string.zynz_new_cancel), Soft, 10.sp, button = true) }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (canCreate) LimeDark else Color(0xFF3A3846))
                        .clickable(enabled = canCreate) {
                            if (edition) onCreateEdition(name) else ready?.build?.invoke(name)?.let(onCreate)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    ZT(stringResource(R.string.zynz_new_create), if (canCreate) Color.White else Color(0xFF6E6A78), 10.sp, button = true)
                }
            }
        }
    }
}

private fun loaderTitle(l: ZLoader) = when (l) {
    ZLoader.Vanilla -> "Vanilla"
    ZLoader.Fabric -> ModLoader.FABRIC.displayName
    ZLoader.Forge -> ModLoader.FORGE.displayName
    ZLoader.NeoForge -> ModLoader.NEOFORGE.displayName
    ZLoader.Quilt -> ModLoader.QUILT.displayName
    ZLoader.OptiFine -> ModLoader.OPTIFINE.displayName
}

@Composable
private fun Label(text: String) = ZT(text, Dim, 9.sp, button = true)

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color(0x33A8DB86) else Field)
            .border(BorderStroke(1.dp, if (selected) LimeC else Line), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) { ZT(text, if (selected) LimeC else Soft, 9.sp) }
}

@Composable
private fun ZT(
    text: String,
    color: Color,
    size: TextUnit,
    modifier: Modifier = Modifier,
    button: Boolean = false,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = if (button) ZynzButtonFont else ZynzFont,
        fontSize = size,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
