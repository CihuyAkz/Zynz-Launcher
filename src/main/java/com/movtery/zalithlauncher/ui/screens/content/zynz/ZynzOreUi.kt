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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/**
 * Komponen bergaya Minecraft Ore UI: panel abu-abu gelap dengan bevel piksel,
 * tombol hijau (utama) dan abu-abu (sekunder), sudut tajam tanpa radius.
 */
object OreColors {
    val Outline = Color(0xFF1E1E1F)
    val Panel = Color(0xFF313233)
    val PanelLight = Color(0xFF48494A)
    val Inset = Color(0xFF1E1E1F)
    val Gray = Color(0xFF6C6C6D)
    val GrayLight = Color(0xFF8B8B8C)
    val GrayDark = Color(0xFF3A3A3B)
    val Green = Color(0xFF3C8527)
    val GreenLight = Color(0xFF52A535)
    val GreenDark = Color(0xFF1D4D13)
    val Text = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFFB1B2B5)
    val TextDisabled = Color(0xFF8B8B8B)
    val Gold = Color(0xFFFFE866)
}

/** Latar dengan outline 2dp, highlight atas/kiri, bayangan bawah/kanan (efek bevel Ore UI). */
fun Modifier.oreBevel(
    fill: Color,
    light: Color,
    dark: Color,
    outline: Color = OreColors.Outline,
    bevel: Dp = 2.dp,
    sunken: Boolean = false,
): Modifier = this.drawBehind {
    val o = 2.dp.toPx()
    val b = bevel.toPx()
    val tl = if (sunken) dark else light
    val br = if (sunken) light else dark
    drawRect(outline)
    drawRect(fill, Offset(o, o), Size(size.width - 2 * o, size.height - 2 * o))
    // highlight atas + kiri
    drawRect(tl, Offset(o, o), Size(size.width - 2 * o, b))
    drawRect(tl, Offset(o, o), Size(b, size.height - 2 * o))
    // bayangan bawah + kanan
    drawRect(br, Offset(o, size.height - o - b), Size(size.width - 2 * o, b))
    drawRect(br, Offset(size.width - o - b, o), Size(b, size.height - 2 * o))
}

/** Panel Ore UI. [inset] = cekung (area pratinjau/daftar). */
@Composable
fun OrePanel(
    modifier: Modifier = Modifier,
    inset: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .oreBevel(
                fill = if (inset) OreColors.Inset else OreColors.Panel,
                light = if (inset) OreColors.PanelLight else OreColors.PanelLight,
                dark = if (inset) OreColors.Panel else OreColors.Inset,
                sunken = inset,
            )
            .padding(contentPadding),
    ) { content() }
}

enum class OreButtonStyle { Primary, Secondary }

@Composable
fun OreButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: OreButtonStyle = OreButtonStyle.Secondary,
    enabled: Boolean = true,
    fontSize: Int = 11,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val primary = style == OreButtonStyle.Primary
    val fill = when {
        !enabled -> OreColors.GrayDark
        primary -> if (pressed) OreColors.GreenDark else OreColors.Green
        else -> if (pressed) OreColors.GrayDark else OreColors.PanelLight
    }
    val light = when {
        !enabled -> OreColors.PanelLight
        primary -> OreColors.GreenLight
        else -> OreColors.Gray
    }
    val dark = when {
        !enabled -> OreColors.Outline
        primary -> OreColors.GreenDark
        else -> OreColors.Outline
    }
    Row(
        modifier = modifier
            .oreBevel(fill, light, dark, sunken = pressed && enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .heightIn(min = 36.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke(this)
        Text(
            text,
            color = if (enabled) OreColors.Text else OreColors.TextDisabled,
            fontFamily = ZynzButtonFont,
            fontSize = fontSize.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Tab berdampingan: yang terpilih hijau, lainnya cekung abu-abu. */
@Composable
fun OreTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    OrePanel(modifier = modifier.fillMaxWidth(), inset = true, contentPadding = PaddingValues(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            labels.forEachIndexed { i, label ->
                val on = i == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .oreBevel(
                            fill = if (on) OreColors.Green else OreColors.Panel,
                            light = if (on) OreColors.GreenLight else OreColors.PanelLight,
                            dark = if (on) OreColors.GreenDark else OreColors.Outline,
                        )
                        .clickable(onClick = { onSelect(i) })
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (on) OreColors.Text else OreColors.TextMuted,
                        fontFamily = ZynzButtonFont,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun OreLabelBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .oreBevel(OreColors.Panel, OreColors.PanelLight, OreColors.Outline, bevel = 1.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = OreColors.Text,
        fontFamily = ZynzFont,
        fontSize = 9.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
