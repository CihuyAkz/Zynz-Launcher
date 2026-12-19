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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Shadow
import androidx.compose.runtime.Immutable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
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
    val GreenPressed = Color(0xFF2F6B1E)
    val Red = Color(0xFFA8342C)
    val RedLight = Color(0xFFD2574D)
    val RedDark = Color(0xFF5A1713)
    val RedPressed = Color(0xFF7E2620)
    val Focus = Color(0xFFFFFFFF)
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

/**
 * Varian tombol sistem desain Ore UI: Hero (aksi utama yang besar), Primary (hijau), Secondary (abu-abu),
 * dan Destructive (merah, aksi yang merusak/menghapus).
 */
enum class OreButtonStyle { Hero, Primary, Secondary, Destructive }

/** Warna satu varian tombol pada satu keadaan. [highlight] = pita atas, [shadow] = pita bawah (tebal). */
@Immutable
class OreButtonColors(
    val fill: Color,
    val highlight: Color,
    val shadow: Color,
    val text: Color,
)

/** Palet tombol Ore. Semua nilai warna tombol ada di sini (dan di [OreColors]) agar mudah disetel. */
fun oreButtonColors(style: OreButtonStyle, pressed: Boolean, enabled: Boolean): OreButtonColors = when {
    !enabled -> OreButtonColors(OreColors.GrayDark, OreColors.GrayDark, OreColors.GrayDark, OreColors.TextDisabled)
    style == OreButtonStyle.Hero || style == OreButtonStyle.Primary -> OreButtonColors(
        fill = if (pressed) OreColors.GreenPressed else OreColors.Green,
        highlight = OreColors.GreenLight,
        shadow = OreColors.GreenDark,
        text = OreColors.Text,
    )
    style == OreButtonStyle.Destructive -> OreButtonColors(
        fill = if (pressed) OreColors.RedPressed else OreColors.Red,
        highlight = OreColors.RedLight,
        shadow = OreColors.RedDark,
        text = OreColors.Text,
    )
    else -> OreButtonColors(
        fill = if (pressed) OreColors.GrayDark else OreColors.PanelLight,
        highlight = OreColors.Gray,
        shadow = OreColors.Outline,
        text = OreColors.Text,
    )
}

/** Tinggi pita bayangan bawah. Hero dibuat lebih tebal; tombol yang ditekan kehilangan pita ini. */
private fun oreButtonBottomBevel(style: OreButtonStyle) = if (style == OreButtonStyle.Hero) 4.dp else 3.dp

/**
 * Bingkai tombol Ore UI: outline gelap 2dp, pita highlight tipis di atas, pita bayangan tebal di bawah,
 * tanpa bevel di sisi kiri/kanan. Saat ditekan pita bawah hilang dan pita atas menjadi gelap (cekung);
 * saat fokus (keyboard/gamepad) ada cincin putih 2dp di sisi luar.
 */
fun Modifier.oreButtonFrame(
    colors: OreButtonColors,
    pressed: Boolean = false,
    focused: Boolean = false,
    enabled: Boolean = true,
    bottomBevel: Dp = 3.dp,
): Modifier = this.drawBehind {
    val ring = if (focused) 2.dp.toPx() else 0f
    val outline = 2.dp.toPx()
    val topBand = 2.dp.toPx()
    val bottomBand = if (pressed) 0f else bottomBevel.toPx()

    if (focused) drawRect(OreColors.Focus)
    drawRect(OreColors.Outline, Offset(ring, ring), Size(size.width - 2 * ring, size.height - 2 * ring))

    val inset = ring + outline
    val innerW = size.width - 2 * inset
    val innerH = size.height - 2 * inset
    if (innerW <= 0f || innerH <= 0f) return@drawBehind
    drawRect(colors.fill, Offset(inset, inset), Size(innerW, innerH))

    if (enabled) {
        drawRect(
            if (pressed) colors.shadow else colors.highlight,
            Offset(inset, inset),
            Size(innerW, topBand.coerceAtMost(innerH)),
        )
        if (bottomBand > 0f) {
            drawRect(
                colors.shadow,
                Offset(inset, inset + innerH - bottomBand),
                Size(innerW, bottomBand.coerceAtMost(innerH)),
            )
        }
    }
}

/** Teks tombol Ore: font Minecraft dengan bayangan jatuh 1 piksel, seperti teks tombol Ore UI asli. */
fun oreButtonTextStyle(): TextStyle = TextStyle(
    fontFamily = ZynzButtonFont,
    shadow = Shadow(color = Color(0x99000000), offset = Offset(2f, 2f), blurRadius = 0f),
)

/**
 * Inti semua tombol Ore ([OreButton] dan [OreButtonSurface]): bingkai, keadaan tekan/fokus, dan
 * pergeseran isi 2dp ke bawah saat ditekan (tombol "turun" ke dalam bingkainya).
 */
@Composable
fun OreButtonCore(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: OreButtonStyle = OreButtonStyle.Secondary,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    minWidth: Dp = 0.dp,
    minHeight: Dp = if (style == OreButtonStyle.Hero) 48.dp else 40.dp,
    content: @Composable RowScope.(colors: OreButtonColors) -> Unit,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val down = pressed && enabled
    val colors = oreButtonColors(style, down, enabled)
    Row(
        modifier = modifier
            .oreButtonFrame(colors, pressed = down, focused = focused && enabled, enabled = enabled, bottomBevel = oreButtonBottomBevel(style))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .padding(contentPadding)
            //2dp outline + 2dp pita atas, 2dp outline + 3dp pita bawah; ditekan: pita bawah hilang, isi turun 2dp
            .padding(start = 2.dp, end = 2.dp, top = if (down) 6.dp else 4.dp, bottom = if (down) 3.dp else 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(colors)
    }
}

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
    OreButtonCore(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
    ) { colors ->
        if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            color = colors.text,
            style = oreButtonTextStyle(),
            fontSize = (if (style == OreButtonStyle.Hero) fontSize + 3 else fontSize).sp,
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
                val colors = oreButtonColors(if (on) OreButtonStyle.Primary else OreButtonStyle.Secondary, pressed = false, enabled = true)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .oreButtonFrame(colors, pressed = false)
                        .clickable(role = Role.Tab, onClick = { onSelect(i) })
                        .padding(start = 2.dp, end = 2.dp, top = 8.dp, bottom = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (on) OreColors.Text else OreColors.TextMuted,
                        style = oreButtonTextStyle(),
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
