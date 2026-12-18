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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/** True bila launcher memakai tema ZYNZ (gaya Ore UI). */
@Composable
fun isZynzOreTheme(): Boolean = LauncherSettings.launcherColorTheme.state == ColorThemeType.ZYNZ

private fun TextStyle.ore() = copy(fontFamily = ZynzFont)

/** Shapes() menuntut CornerBasedShape, bukan RectangleShape; sudut 0dp = persegi. */
private val OreSquareShape: CornerBasedShape = RoundedCornerShape(0.dp)

/**
 * Menimpa bentuk (tanpa sudut membulat), font piksel, dan warna Material
 * agar komponen katalog asli Zalith 2 tampil bergaya Ore UI.
 * Hanya aktif pada tema ZYNZ; tema lain memakai konten apa adanya.
 */
@Composable
fun ZynzOreScope(content: @Composable () -> Unit) {
    if (!isZynzOreTheme()) {
        content()
        return
    }
    val t = MaterialTheme.typography
    val c = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = c.copy(
            primary = OreColors.Green,
            onPrimary = OreColors.Text,
            primaryContainer = OreColors.Green,
            onPrimaryContainer = OreColors.Text,
            secondaryContainer = OreColors.Green,
            onSecondaryContainer = OreColors.Text,
            surfaceVariant = OreColors.PanelLight,
            onSurfaceVariant = OreColors.TextMuted,
            outline = OreColors.Outline,
            outlineVariant = OreColors.GrayDark,
        ),
        shapes = Shapes(
            extraSmall = OreSquareShape,
            small = OreSquareShape,
            medium = OreSquareShape,
            large = OreSquareShape,
            extraLarge = OreSquareShape,
        ),
        typography = t.copy(
            displayLarge = t.displayLarge.ore(), displayMedium = t.displayMedium.ore(), displaySmall = t.displaySmall.ore(),
            headlineLarge = t.headlineLarge.ore(), headlineMedium = t.headlineMedium.ore(), headlineSmall = t.headlineSmall.ore(),
            titleLarge = t.titleLarge.ore(), titleMedium = t.titleMedium.ore(), titleSmall = t.titleSmall.ore(),
            bodyLarge = t.bodyLarge.ore(), bodyMedium = t.bodyMedium.ore(), bodySmall = t.bodySmall.ore(),
            labelLarge = t.labelLarge.ore(), labelMedium = t.labelMedium.ore(), labelSmall = t.labelSmall.ore(),
        ),
        content = content,
    )
}

/** Panel cekung berbingkai Ore untuk daftar hasil (kiri). */
@Composable
fun Modifier.oreListPane(): Modifier =
    if (!isZynzOreTheme()) this
    else this
        .padding(top = 12.dp, bottom = 12.dp, start = 4.dp, end = 6.dp)
        .oreBevel(OreColors.Inset, OreColors.PanelLight, OreColors.Panel, sunken = true)

/** Panel timbul berbingkai Ore untuk filter (kanan). */
@Composable
fun Modifier.oreFilterPane(): Modifier =
    if (!isZynzOreTheme()) this
    else this
        .padding(top = 12.dp, bottom = 12.dp, end = 12.dp)
        .oreBevel(OreColors.Panel, OreColors.PanelLight, OreColors.Outline)

@Composable
fun oreFilterPadding(default: PaddingValues): PaddingValues =
    if (isZynzOreTheme()) PaddingValues(12.dp) else default

data class OreRailItem(
    val key: TitledNavKey,
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val dividerBefore: Boolean = false,
)

/**
 * Rail kategori katalog seperti Zalith 2 (ikon + label, urutan sama),
 * dengan tombol bevel Ore: kategori terpilih berwarna hijau.
 */
@Composable
fun OreCatalogRail(
    items: List<OreRailItem>,
    selected: TitledNavKey?,
    onSelect: (TitledNavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    OrePanel(
        modifier = modifier
            .padding(start = 8.dp, top = 12.dp, bottom = 12.dp)
            .width(84.dp)
            .fillMaxHeight(),
        contentPadding = PaddingValues(5.dp),
    ) {
        Column(
            modifier = Modifier.verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items.forEach { item ->
                if (item.dividerBefore) {
                    Box(
                        Modifier
                            .padding(vertical = 3.dp)
                            .fillMaxWidth()
                            .height(2.dp)
                            .oreBevel(OreColors.Outline, OreColors.Outline, OreColors.Outline, bevel = 0.dp)
                    )
                }
                val on = selected == item.key
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .oreBevel(
                            fill = if (on) OreColors.Green else OreColors.PanelLight,
                            light = if (on) OreColors.GreenLight else OreColors.Gray,
                            dark = if (on) OreColors.GreenDark else OreColors.Outline,
                        )
                        .clickable { onSelect(item.key) }
                        .padding(horizontal = 3.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(item.icon),
                        contentDescription = null,
                        tint = if (on) OreColors.Text else OreColors.TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(item.label),
                        color = if (on) OreColors.Text else OreColors.TextMuted,
                        fontFamily = ZynzButtonFont,
                        fontSize = 8.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
