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

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.download.addon.favorites.FavoriteProjectsRepository
import com.movtery.zalithlauncher.game.download.addon.platform.Platform
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformClasses
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformDisplayLabel
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformFilterCode
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformSearchData
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformSortField
import com.movtery.zalithlauncher.game.download.addon.utils.getMcmodTitle
import com.movtery.zalithlauncher.game.version.mod.InstalledMod
import com.movtery.zalithlauncher.ui.AndroidStringText
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.screens.content.download.addon.elements.AddonIcon
import com.movtery.zalithlauncher.ui.screens.content.download.addon.elements.SearchAddonState
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzColors
import com.movtery.zalithlauncher.ui.theme.ZynzFont
import com.movtery.zalithlauncher.utils.formatNumberByLocale
import kotlinx.coroutines.delay
import org.jackhuang.hmcl.addon.AddonProjectInfo

/*
 * Katalog gaya Zynz (layar `content` pada HTML: .zynz-catalog-*).
 *
 * Semua komponen di sini hanya lapisan tampilan. Data, pencarian, halaman, filter, favorit,
 * dan unduhan tetap memakai logika asli Zalith (SearchScreenViewModel, FavoriteProjectsRepository,
 * QuickDownloadOperation, DownloadAddonScreen). Detail proyek TIDAK dijadikan modal: layar detail
 * asli dipertahankan karena memuat versi, dependensi, dan pemilihan instance tujuan.
 */

private val ZynzEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

private val PanelColor = Color(0xA81D1C25)
private val SidebarColor = Color(0xD922202B)
private val FieldColor = Color(0xE6272531)
private val LineColor = Color(0x17FFFFFF)
private val LineStrong = Color(0x21FFFFFF)
private val SoftText = Color(0xFFAAA6B4)
private val DimText = Color(0xFF9692A0)
private val LimeSoft = Color(0xFFB7E49A)
private val Purple = Color(0xFF6646A1)
private val Pink = Color(0xFFE6A4C9)

// ---------------------------------------------------------------------------------------------
// Sidebar BROWSE CATALOG
// ---------------------------------------------------------------------------------------------

/**
 * Satu baris sidebar katalog.
 * @param key tujuan navigasi asli Zalith
 * @param glyph simbol kecil di kotak ikon (sama dengan HTML)
 * @param tag teks kecil di kanan (mis. MODS, 3 SAVED)
 */
data class ZynzCatalogNav(
    val key: TitledNavKey,
    val glyph: String,
    @StringRes val title: Int,
    val tag: @Composable () -> String,
    val dividerBefore: Boolean = false,
)

@Composable
fun ZynzCatalogSidebar(
    items: List<ZynzCatalogNav>,
    selected: TitledNavKey?,
    onSelect: (TitledNavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier = modifier
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
            .width(160.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(SidebarColor)
            .border(BorderStroke(1.dp, LineColor), shape)
            .verticalScroll(rememberScrollState())
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ZText(
            stringResource(R.string.zynz_catalog_browse),
            color = SoftText, size = 8.sp, button = true,
            modifier = Modifier.padding(start = 7.dp, top = 3.dp, bottom = 7.dp),
        )
        items.forEach { item ->
            if (item.dividerBefore) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .height(1.dp)
                        .background(Color(0x1AFFFFFF))
                )
            }
            ZynzCatalogNavRow(item, active = selected == item.key, onClick = { onSelect(item.key) })
        }
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ZText(stringResource(R.string.zynz_catalog_source_foot), color = Color(0xFF8F8B99), size = 7.sp)
            ZText(stringResource(R.string.zynz_catalog_source_names), color = LimeSoft, size = 7.sp)
            ZText(stringResource(R.string.zynz_catalog_source_desc), color = Color(0xFF8F8B99), size = 7.sp)
        }
    }
}

@Composable
private fun ZynzCatalogNavRow(item: ZynzCatalogNav, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(if (active) Color(0x406846A3) else Color.Transparent)
            .border(
                BorderStroke(1.dp, if (active) Color(0x4DA681DE) else Color.Transparent),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (active) Purple else Color(0x11FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            Text(item.glyph, color = if (active) Color.White else LimeSoft, fontSize = 13.sp)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            ZText(
                stringResource(item.title),
                color = if (active) Color.White else Color(0xFFD5D1DC),
                size = 10.sp, maxLines = 1,
            )
            ZText(item.tag(), color = Color(0xFF898593), size = 7.sp, button = true, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Layar pencarian: header, toolbar, grid, paginasi
// ---------------------------------------------------------------------------------------------

/**
 * Pengganti `Row { ResultListLayout + SearchFilter }` di `SearchAddonScreen` saat tema ZYNZ.
 * Semua state datang dari `SearchScreenViewModel`; fungsi ini tidak menyimpan state pencarian.
 */
@Composable
fun ZynzCatalogSearchLayout(
    classes: PlatformClasses,
    searchState: SearchAddonState,
    platform: Platform,
    enablePlatform: Boolean,
    onPlatformChange: (Platform) -> Unit,
    searchName: String,
    onSearchNameChange: (String) -> Unit,
    onSearch: () -> Unit,
    gameVersion: String,
    onGameVersionChange: (String) -> Unit,
    versionSuggestions: List<String>,
    sortField: PlatformSortField,
    onSortFieldChange: (PlatformSortField) -> Unit,
    allCategories: List<PlatformFilterCode>,
    categories: List<PlatformFilterCode>,
    onCategoriesChange: (List<PlatformFilterCode>) -> Unit,
    enableModLoader: Boolean,
    modloaders: List<PlatformDisplayLabel>,
    modloader: PlatformDisplayLabel?,
    onModLoaderChange: (PlatformDisplayLabel?) -> Unit,
    onResetFilters: () -> Unit,
    onReload: () -> Unit,
    onPreviousPage: (pageNumber: Int) -> Unit,
    onNextPage: (pageNumber: Int, isLastPage: Boolean) -> Unit,
    swapToDownload: (Platform, projectId: String, iconUrl: String?) -> Unit,
    installedInfo: ((Platform, projectId: String) -> InstalledMod?)?,
    onQuickDownload: ((PlatformSearchData) -> Unit)?,
    modifier: Modifier = Modifier,
    /** Aksi tambahan bawaan layar (mis. tombol Import modpack), dirender di header. */
    extraActions: (LazyListScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        CatalogHeader(
            platform = platform,
            enablePlatform = enablePlatform,
            onPlatformChange = onPlatformChange,
            extraActions = extraActions,
        )

        CatalogToolbar(
            searchName = searchName,
            onSearchNameChange = onSearchNameChange,
            onSearch = onSearch,
            gameVersion = gameVersion,
            onGameVersionChange = onGameVersionChange,
            versionSuggestions = versionSuggestions,
            sortField = sortField,
            onSortFieldChange = onSortFieldChange,
            allCategories = allCategories,
            categories = categories,
            onCategoriesChange = onCategoriesChange,
            enableModLoader = enableModLoader,
            modloaders = modloaders,
            modloader = modloader,
            onModLoaderChange = onModLoaderChange,
        )

        val panelShape = RoundedCornerShape(5.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(panelShape)
                .background(PanelColor)
                .border(BorderStroke(1.dp, LineColor), panelShape)
                .padding(11.dp),
        ) {
            val page = (searchState as? SearchAddonState.Success)?.page

            CatalogResultsHead(
                classes = classes,
                count = page?.data?.size,
                onReset = onResetFilters,
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (searchState) {
                    is SearchAddonState.Searching -> CatalogMessage(loading = true)
                    is SearchAddonState.Error -> CatalogError(searchState, onReload)
                    is SearchAddonState.Success -> {
                        if (searchState.page.data.isEmpty()) {
                            CatalogMessage(loading = false)
                        } else {
                            CatalogGrid(
                                classes = classes,
                                data = searchState.page.data,
                                swapToDownload = swapToDownload,
                                installedInfo = installedInfo,
                                onQuickDownload = onQuickDownload,
                            )
                        }
                    }
                }
            }

            if (page != null) {
                CatalogPagination(
                    pageNumber = page.pageNumber,
                    totalPage = page.totalPage,
                    isLastPage = page.isLastPage,
                    onPrevious = { onPreviousPage(page.pageNumber) },
                    onNext = { onNextPage(page.pageNumber, page.isLastPage) },
                )
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp)
                    .height(1.dp)
                    .background(Color(0x0FFFFFFF))
            )
            ZText(
                stringResource(R.string.zynz_catalog_disclaimer),
                color = Color(0xFF817D8B), size = 8.sp,
                modifier = Modifier.padding(top = 5.dp),
            )
        }
    }
}

@Composable
private fun CatalogHeader(
    platform: Platform,
    enablePlatform: Boolean,
    onPlatformChange: (Platform) -> Unit,
    extraActions: (LazyListScope.() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ZText(stringResource(R.string.zynz_catalog_eyebrow), color = Color(0xFFA8DB86), size = 8.sp, button = true)
            ZText(stringResource(R.string.zynz_catalog_title), color = Color.White, size = 22.sp, button = true)
            ZText(stringResource(R.string.zynz_catalog_subtitle), color = SoftText, size = 9.sp, maxLines = 1)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (enablePlatform) {
                Platform.entries.forEach { entry ->
                    SourceChip(
                        text = entry.displayName.uppercase(),
                        selected = entry == platform,
                        onClick = { if (entry != platform) onPlatformChange(entry) },
                    )
                }
            } else {
                SourceChip(text = platform.displayName.uppercase(), selected = true, onClick = {})
            }
            if (extraActions != null) {
                LazyColumn(
                    modifier = Modifier.width(170.dp).heightIn(max = 56.dp),
                    content = extraActions,
                )
            }
        }
    }
}

/** Judul halaman katalog sederhana (Favorites, Search by ID): eyebrow, judul, ringkasan. */
@Composable
fun ZynzCatalogPageHeader(
    @StringRes eyebrow: Int,
    @StringRes title: Int,
    @StringRes summary: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ZText(stringResource(eyebrow), color = Color(0xFFA8DB86), size = 8.sp, button = true)
        ZText(stringResource(title), color = Color.White, size = 22.sp, button = true)
        ZText(stringResource(summary), color = SoftText, size = 9.sp, maxLines = 2)
    }
}

@Composable
private fun SourceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) Color(0x2988CC5A) else Color(0x0BFFFFFF))
            .border(BorderStroke(1.dp, if (selected) Color(0x5BA4D780) else Color(0x24FFFFFF)), shape)
            .clickable(enabled = !selected, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        ZText(text, color = if (selected) LimeSoft else Color(0xFFB9B5C2), size = 8.sp, button = true)
    }
}

@Composable
private fun CatalogToolbar(
    searchName: String,
    onSearchNameChange: (String) -> Unit,
    onSearch: () -> Unit,
    gameVersion: String,
    onGameVersionChange: (String) -> Unit,
    versionSuggestions: List<String>,
    sortField: PlatformSortField,
    onSortFieldChange: (PlatformSortField) -> Unit,
    allCategories: List<PlatformFilterCode>,
    categories: List<PlatformFilterCode>,
    onCategoriesChange: (List<PlatformFilterCode>) -> Unit,
    enableModLoader: Boolean,
    modloaders: List<PlatformDisplayLabel>,
    modloader: PlatformDisplayLabel?,
    onModLoaderChange: (PlatformDisplayLabel?) -> Unit,
) {
    val searchRow: @Composable (Modifier) -> Unit = { m ->
        Row(
            modifier = m,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ZynzTextField(
                value = searchName,
                onValueChange = onSearchNameChange,
                placeholder = stringResource(R.string.zynz_catalog_search_hint),
                onSearch = onSearch,
                modifier = Modifier.weight(1f).height(36.dp),
            )
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF4C9137))
                    .border(BorderStroke(1.dp, Color(0x29FFFFFF)), RoundedCornerShape(4.dp))
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                ZText(stringResource(R.string.zynz_catalog_search_btn), color = Color.White, size = 10.sp, button = true)
            }
        }
    }

    val filters = buildList<@Composable (Modifier) -> Unit> {
        add { m -> FilterBox(stringResource(R.string.zynz_catalog_filter_version), m) {
            var open by remember { mutableStateOf(false) }
            Box {
                ZynzTextField(
                    value = gameVersion,
                    onValueChange = onGameVersionChange,
                    placeholder = stringResource(R.string.zynz_catalog_filter_version_hint),
                    onSearch = onSearch,
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    trailing = {
                        if (versionSuggestions.isNotEmpty()) {
                            Text(
                                "▾", color = SoftText, fontSize = 11.sp,
                                modifier = Modifier
                                    .clickable { open = true }
                                    .padding(start = 6.dp, end = 2.dp),
                            )
                        }
                    },
                )
                DropdownMenu(
                    expanded = open && versionSuggestions.isNotEmpty(),
                    onDismissRequest = { open = false },
                    modifier = Modifier.background(Color(0xFF22212C)).heightIn(max = 300.dp),
                ) {
                    versionSuggestions.forEach { version ->
                        DropdownMenuItem(
                            text = { ZText(version, color = Color.White, size = 10.sp) },
                            onClick = {
                                open = false
                                onGameVersionChange(version)
                                onSearch()
                            },
                        )
                    }
                }
            }
        } }

        add { m -> FilterBox(stringResource(R.string.zynz_catalog_filter_sort), m) {
            val options = PlatformSortField.entries.map { field ->
                ZynzOption(stringResource(field.getDisplayName()), field == sortField) {
                    if (field != sortField) onSortFieldChange(field)
                }
            }
            ZynzDropdown(valueText = options.firstOrNull { it.selected }?.label ?: "", options = options)
        } }

        if (enableModLoader) {
            add { m -> FilterBox(stringResource(R.string.zynz_catalog_filter_loader), m) {
                val any = stringResource(R.string.zynz_catalog_any_loader)
                val options = buildList {
                    add(ZynzOption(any, modloader == null) { onModLoaderChange(null) })
                    modloaders.forEach { loader ->
                        add(ZynzOption(loader.getDisplayName(), loader == modloader) {
                            if (loader != modloader) onModLoaderChange(loader)
                        })
                    }
                }
                ZynzDropdown(valueText = modloader?.getDisplayName() ?: any, options = options)
            } }
        }

        if (allCategories.isNotEmpty()) {
            add { m -> FilterBox(stringResource(R.string.zynz_catalog_filter_category), m) {
                val all = stringResource(R.string.zynz_catalog_all_categories)
                val options = buildList {
                    add(ZynzOption(all, categories.isEmpty()) {
                        if (categories.isNotEmpty()) onCategoriesChange(emptyList())
                    })
                    allCategories.forEach { category ->
                        add(ZynzOption(
                            stringResource(category.getDisplayName()),
                            categories.size == 1 && categories.first() == category,
                        ) {
                            onCategoriesChange(listOf(category))
                        })
                    }
                }
                val valueText = when (categories.size) {
                    0 -> all
                    1 -> stringResource(categories.first().getDisplayName())
                    else -> stringResource(R.string.zynz_catalog_n_categories, categories.size)
                }
                ZynzDropdown(valueText = valueText, options = options)
            } }
        }
    }

    // Lebar >= 700dp: satu baris seperti HTML. Lebih sempit (portrait): pencarian di atas, filter dua per baris.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 700.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                searchRow(Modifier.weight(1.6f))
                filters.forEach { f -> f(Modifier.weight(0.8f)) }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                searchRow(Modifier.fillMaxWidth())
                filters.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        pair.forEach { f -> f(Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogResultsHead(
    classes: PlatformClasses,
    count: Int?,
    onReset: () -> Unit,
) {
    val kicker: Int
    val heading: Int
    val summary: Int
    when (classes) {
        PlatformClasses.MOD -> {
            kicker = R.string.zynz_catalog_kicker_mod
            heading = R.string.zynz_catalog_heading_mod
            summary = R.string.zynz_catalog_summary_mod
        }
        PlatformClasses.MOD_PACK -> {
            kicker = R.string.zynz_catalog_kicker_modpack
            heading = R.string.zynz_catalog_heading_modpack
            summary = R.string.zynz_catalog_summary_modpack
        }
        PlatformClasses.RESOURCE_PACK -> {
            kicker = R.string.zynz_catalog_kicker_resourcepack
            heading = R.string.zynz_catalog_heading_resourcepack
            summary = R.string.zynz_catalog_summary_resourcepack
        }
        PlatformClasses.SHADERS -> {
            kicker = R.string.zynz_catalog_kicker_shader
            heading = R.string.zynz_catalog_heading_shader
            summary = R.string.zynz_catalog_summary_shader
        }
        PlatformClasses.SAVES -> {
            kicker = R.string.zynz_catalog_kicker_saves
            heading = R.string.zynz_catalog_heading_saves
            summary = R.string.zynz_catalog_summary_saves
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ZText(stringResource(kicker), color = Color(0xFFA8DB86), size = 8.sp, button = true)
            ZText(stringResource(heading), color = Color(0xFFF3F0F7), size = 16.sp, button = true)
            ZText(stringResource(summary), color = Color(0xFFA7A3B1), size = 8.sp, maxLines = 1)
        }
        if (count != null) {
            ZText(stringResource(R.string.zynz_catalog_count, count), color = Color(0xFFAAA6B4), size = 8.sp)
        }
        val shape = RoundedCornerShape(3.dp)
        Box(
            modifier = Modifier
                .clip(shape)
                .background(Color(0x0DFFFFFF))
                .border(BorderStroke(1.dp, Color(0x21FFFFFF)), shape)
                .clickable(onClick = onReset)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            ZText(stringResource(R.string.zynz_catalog_reset), color = Color(0xFFD5D1DD), size = 8.sp, button = true)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x14FFFFFF)))
}

@Composable
private fun CatalogMessage(loading: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color(0xFFA8DB86),
                trackColor = Color(0x2BFFFFFF),
                strokeWidth = 2.dp,
            )
        }
        ZText(
            stringResource(if (loading) R.string.zynz_catalog_loading else R.string.zynz_catalog_empty),
            color = Color(0xFFD9D5E1), size = 11.sp, button = true, textAlign = TextAlign.Center,
        )
        ZText(
            stringResource(if (loading) R.string.zynz_catalog_loading_desc else R.string.zynz_catalog_empty_desc),
            color = DimText, size = 9.sp, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CatalogError(state: SearchAddonState.Error, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ZText(
            stringResource(R.string.zynz_catalog_error),
            color = Color(0xFFFFB4AB), size = 11.sp, button = true, textAlign = TextAlign.Center,
        )
        AndroidStringText(
            text = androidText(R.string.download_addon_failed_to_get_result, state.message),
            style = TextStyle(color = DimText),
            fontSize = 9.sp,
            fontFamily = ZynzFont,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        ZynzPillButton(stringResource(R.string.zynz_catalog_retry), onClick = onRetry)
    }
}

@Composable
private fun CatalogGrid(
    classes: PlatformClasses,
    data: List<Pair<PlatformSearchData, AddonProjectInfo?>>,
    swapToDownload: (Platform, projectId: String, iconUrl: String?) -> Unit,
    installedInfo: ((Platform, projectId: String) -> InstalledMod?)?,
    onQuickDownload: ((PlatformSearchData) -> Unit)?,
) {
    val context = LocalContext.current
    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Adaptive(minSize = 270.dp),
        contentPadding = PaddingValues(start = 3.dp, end = 3.dp, top = 11.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        items(data.size) { index ->
            val (item, mcmod) = data[index]
            val platform = remember(item) { item.platform() }
            val projectId = remember(item) { item.platformId() }
            val iconUrl = remember(item) { item.platformIconUrl() }
            val title = remember(item, mcmod) { mcmod.getMcmodTitle(item.platformTitle(), context) }

            ZynzCatalogCard(
                index = index,
                title = title,
                description = remember(item) { item.platformDescription() },
                iconUrl = iconUrl,
                authors = remember(item) { item.platformAuthors() },
                downloads = remember(item) { item.platformDownloadCount() },
                follows = remember(item) { item.platformFollows() },
                loaders = remember(item) { item.platformModLoaders()?.map { it.getDisplayName() }.orEmpty() },
                categories = remember(item, classes) {
                    item.platformCategories(classes)?.sortedBy { it.index() }.orEmpty()
                },
                installed = installedInfo?.invoke(platform, projectId) != null,
                favorite = FavoriteProjectsRepository.isFavorite(platform, projectId),
                onFavorite = { FavoriteProjectsRepository.toggle(item, classes) },
                onQuickInstall = onQuickDownload?.let { handler -> { handler(item) } },
                onClick = { swapToDownload(platform, projectId, iconUrl) },
            )
        }
    }
}

/** Kartu proyek (`.zynz-catalog-card` pada HTML). */
@Composable
private fun ZynzCatalogCard(
    index: Int,
    title: String,
    description: String,
    iconUrl: String?,
    authors: List<String>?,
    downloads: Long,
    follows: Long?,
    loaders: List<String>,
    categories: List<PlatformFilterCode>,
    installed: Boolean,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onQuickInstall: (() -> Unit)?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(5.dp)

    // Animasi masuk 230 ms (zynz-catalog-card-enter), tertunda berjenjang
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(5) * 20L)
        progress.animateTo(1f, tween(230, easing = ZynzEase))
    }

    val tagTexts = buildList {
        addAll(loaders)
        categories.forEach { add(stringResource(it.getDisplayName())) }
    }.take(4)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 112.dp)
            .graphicsLayer {
                alpha = progress.value
                translationY = (1f - progress.value) * 8.dp.toPx()
            }
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(Color(0x8A423D52), Color(0xC2222130)))
            )
            .border(BorderStroke(1.dp, Color(0x1AFFFFFF)), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(shape)
                    .background(Color(0xFF383447))
                    .border(BorderStroke(1.dp, Color(0x1AFFFFFF)), shape),
            ) {
                AddonIcon(size = 44.dp, iconUrl = iconUrl)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ZText(title, color = Color.White, size = 11.sp, maxLines = 1)
                ZText(description, color = SoftText, size = 8.sp, maxLines = 2, lineHeight = 12.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ZText("⬇ " + formatNumberByLocale(context, downloads), color = LimeSoft, size = 8.sp, maxLines = 1)
                    follows?.let {
                        ZText("★ " + formatNumberByLocale(context, it), color = SoftText, size = 8.sp, maxLines = 1)
                    }
                    authors?.takeIf { it.isNotEmpty() }?.let {
                        ZText(
                            it.joinToString(", "), color = SoftText, size = 8.sp, maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                if (tagTexts.isNotEmpty() || installed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (installed) {
                            TagChip(stringResource(R.string.zynz_catalog_installed), highlighted = true)
                        }
                        tagTexts.forEach { TagChip(it) }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x0FFFFFFF)))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onQuickInstall != null) {
                ZText(
                    stringResource(R.string.zynz_catalog_quick_install),
                    color = SoftText, size = 8.sp, button = true,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(onClick = onQuickInstall)
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (favorite) "♥" else "♡",
                color = Pink,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(onClick = onFavorite)
                    .padding(horizontal = 6.dp),
            )
        }
    }
}

@Composable
private fun TagChip(text: String, highlighted: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (highlighted) Color(0x3377D34C) else Color(0x12FFFFFF))
            .padding(horizontal = 5.dp, vertical = 3.dp),
    ) {
        ZText(
            text,
            color = if (highlighted) LimeSoft else Color(0xFFC4BFCC),
            size = 7.sp, button = true, maxLines = 1,
        )
    }
}

@Composable
private fun CatalogPagination(
    pageNumber: Int,
    totalPage: Int,
    isLastPage: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZynzPillButton(
            stringResource(R.string.zynz_catalog_prev),
            enabled = pageNumber > 1,
            onClick = onPrevious,
        )
        ZText(
            stringResource(R.string.zynz_catalog_page, pageNumber, totalPage.coerceAtLeast(pageNumber)),
            color = DimText, size = 8.sp,
        )
        ZynzPillButton(
            stringResource(R.string.zynz_catalog_next),
            enabled = !isLastPage,
            onClick = onNext,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Komponen kecil bersama
// ---------------------------------------------------------------------------------------------

private data class ZynzOption(val label: String, val selected: Boolean, val onClick: () -> Unit)

@Composable
private fun FilterBox(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        ZText(label, color = Color(0xFF9F9BA9), size = 7.sp, button = true, maxLines = 1)
        content()
    }
}

@Composable
private fun ZynzDropdown(valueText: String, options: List<ZynzOption>) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(shape)
                .background(FieldColor)
                .border(BorderStroke(1.dp, if (expanded) Color(0xFF8BC86B) else Color(0x21FFFFFF)), shape)
                .clickable { expanded = true }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZText(valueText, color = Color(0xFFF3F0F7), size = 9.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text("▾", color = SoftText, fontSize = 11.sp)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF22212C)).heightIn(max = 320.dp),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        ZText(
                            option.label,
                            color = if (option.selected) ZynzColors.Lime else Color(0xFFF0EDF5),
                            size = 10.sp,
                        )
                    },
                    onClick = {
                        expanded = false
                        option.onClick()
                    },
                )
            }
        }
    }
}

@Composable
private fun ZynzTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(4.dp)
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .clip(shape)
            .background(FieldColor)
            .border(BorderStroke(1.dp, if (focused) Color(0xFF8BC86B) else Color(0x21FFFFFF)), shape)
            .onFocusChanged { focused = it.hasFocus },
        singleLine = true,
        textStyle = TextStyle(color = Color(0xFFF3F0F7), fontFamily = ZynzFont, fontSize = 10.sp),
        cursorBrush = SolidColor(ZynzColors.Lime),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        ZText(placeholder, color = Color(0xFF7F7B8A), size = 10.sp, maxLines = 1)
                    }
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

@Composable
private fun ZynzPillButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 29.dp)
            .clip(shape)
            .background(if (enabled) Color(0xFF4C9137) else Color(0x14FFFFFF))
            .border(BorderStroke(1.dp, Color(0x29FFFFFF)), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        ZText(text, color = if (enabled) Color.White else Color(0xFF6E6A78), size = 9.sp, button = true)
    }
}

/** Teks Zynz: Monocraft untuk isi, Minecraft Fifty (`button = true`) untuk judul dan tombol. */
@Composable
private fun ZText(
    text: String,
    color: Color,
    size: TextUnit,
    modifier: Modifier = Modifier,
    button: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = if (button) ZynzButtonFont else ZynzFont,
        fontSize = size,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        lineHeight = lineHeight,
    )
}
