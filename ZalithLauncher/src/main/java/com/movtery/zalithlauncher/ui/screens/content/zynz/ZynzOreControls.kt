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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont

// ---------------------------------------------------------------------------
// Warna dan ukuran dipindahkan dari CSS prototipe (.zynz-switch, .zynz-slider)
// ---------------------------------------------------------------------------

private val SwitchOff = Color(0xFF55535D)
private val SwitchOn = Color(0xFF438C30)
private val SwitchOffBorder = Color(0x2BFFFFFF)
private val SwitchOnBorder = Color(0xFF7FBE5D)
private val ThumbFill = Color(0xFFD2D1D5)
private val ThumbBorder = Color(0xFFF8F8F8)
private val ThumbShadow = Color(0xFF555555)

private val TrackEmpty = Color(0xFF54525D)
private val TrackFill = Color(0xFF4B9834)
private val TrackBorder = Color(0x2BFFFFFF)
private val SliderThumbFill = Color(0xFFCFD0D2)
private val SliderThumbRing = Color(0xFFF6F6F7)
private val SliderThumbInner = Color(0xFFECECEF)
private val SliderThumbShadow = Color(0xFF56545E)

/** Saklar Ore: trek persegi 42x23dp, kenop persegi yang bergeser 19dp saat aktif. */
@Composable
fun OreSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "OreSwitch"
    )
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .size(width = 42.dp, height = 23.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(2.dp)
                .background(lerp(SwitchOff, SwitchOn, progress))
                .border(1.dp, lerp(SwitchOffBorder, SwitchOnBorder, progress))
        )
        Box(
            Modifier
                .offset(x = 5.dp + 19.dp * progress, y = 5.dp)
                .size(15.dp)
        ) {
            Box(Modifier.fillMaxSize().offset(y = 2.dp).background(ThumbShadow))
            Box(Modifier.fillMaxSize().background(ThumbFill).border(1.dp, ThumbBorder))
        }
    }
}

/** Kenop slider: persegi 17x19dp berbingkai terang dengan bayangan bawah 2dp. */
@Composable
fun OreSliderThumb(enabled: Boolean = true) {
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.5f)
            .size(width = 17.dp, height = 21.dp)
    ) {
        Box(
            Modifier
                .size(width = 17.dp, height = 19.dp)
                .offset(y = 2.dp)
                .background(SliderThumbShadow)
        )
        Box(
            Modifier
                .size(width = 17.dp, height = 19.dp)
                .background(SliderThumbFill)
                .border(2.dp, SliderThumbRing)
        ) {
            Box(Modifier.matchParentSize().padding(2.dp).border(2.dp, SliderThumbInner))
        }
    }
}

/** Trek slider: tinggi 8dp, bagian terisi hijau, sisanya abu-abu, bingkai tipis. */
@Composable
fun OreSliderTrack(
    state: SliderState,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
) {
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((state.value - valueRange.start) / span).coerceIn(0f, 1f)
    Box(
        Modifier
            .alpha(if (enabled) 1f else 0.5f)
            .fillMaxWidth()
            .height(8.dp)
            .background(TrackEmpty)
            .border(1.dp, TrackBorder)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(TrackFill)
        )
    }
}

/** Slider Material dengan kenop dan trek Ore. */
@Composable
fun OreSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val state = rememberSliderState(
        value = value,
        steps = steps,
        trackRange = valueRange,
    )
    Slider(
        state = state,
        onValueChange = {
            onValueChange(it)
            state.value = it
        },
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        thumb = { OreSliderThumb(enabled) },
        track = { OreSliderTrack(it, valueRange, enabled) }
    )
}

enum class OreTone { Green, Gray, Red }

/** Memetakan warna tombol Material ke nada tombol Ore (utama = hijau, error = merah, lainnya = abu-abu). */
@Composable
fun oreToneOf(colors: ButtonColors): OreTone {
    val scheme = MaterialTheme.colorScheme
    return when (colors.containerColor) {
        scheme.error, scheme.errorContainer -> OreTone.Red
        scheme.primary -> OreTone.Green
        else -> OreTone.Gray
    }
}

/** Tombol bevel Ore (hijau/abu-abu/merah); tekan = cekung. */
@Composable
fun OreButtonSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: OreTone = OreTone.Green,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    minWidth: androidx.compose.ui.unit.Dp = 64.dp,
    minHeight: androidx.compose.ui.unit.Dp = 40.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val fill: Color
    val light: Color
    val dark: Color
    when {
        !enabled -> { fill = OreColors.GrayDark; light = OreColors.PanelLight; dark = OreColors.Outline }
        tone == OreTone.Green -> {
            fill = if (pressed) OreColors.GreenDark else OreColors.Green
            light = OreColors.GreenLight; dark = OreColors.GreenDark
        }
        tone == OreTone.Red -> {
            fill = if (pressed) Color(0xFF6E1F1A) else Color(0xFFA8342C)
            light = Color(0xFFD2574D); dark = Color(0xFF5A1713)
        }
        else -> {
            fill = if (pressed) OreColors.GrayDark else OreColors.PanelLight
            light = OreColors.Gray; dark = OreColors.Outline
        }
    }
    Row(
        modifier = modifier
            .oreBevel(fill, light, dark, sunken = pressed && enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides (if (enabled) OreColors.Text else OreColors.TextDisabled)
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontFamily = ZynzButtonFont)) {
                content()
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pembungkus tombol Material: tampil sebagai tombol Ore pada tema ZYNZ,
// dan tetap Material biasa pada tema lain. Tanda tangannya sama dengan aslinya
// sehingga cukup diganti lewat alias import.
// ---------------------------------------------------------------------------

@Composable
fun OreAwareButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.ButtonDefaults.shape,
    colors: ButtonColors = androidx.compose.material3.ButtonDefaults.buttonColors(),
    elevation: androidx.compose.material3.ButtonElevation? = androidx.compose.material3.ButtonDefaults.buttonElevation(),
    border: androidx.compose.foundation.BorderStroke? = null,
    contentPadding: PaddingValues = androidx.compose.material3.ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isZynzOreTheme()) {
        OreButtonSurface(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            tone = oreToneOf(colors),
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
            contentPadding = contentPadding,
            content = content
        )
    } else {
        androidx.compose.material3.Button(
            onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
            colors = colors, elevation = elevation, border = border,
            contentPadding = contentPadding, interactionSource = interactionSource, content = content
        )
    }
}

@Composable
fun OreAwareFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.ButtonDefaults.filledTonalShape,
    colors: ButtonColors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(),
    elevation: androidx.compose.material3.ButtonElevation? = androidx.compose.material3.ButtonDefaults.filledTonalButtonElevation(),
    border: androidx.compose.foundation.BorderStroke? = null,
    contentPadding: PaddingValues = androidx.compose.material3.ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isZynzOreTheme()) {
        OreButtonSurface(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            tone = oreToneOf(colors),
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
            contentPadding = contentPadding,
            content = content
        )
    } else {
        androidx.compose.material3.FilledTonalButton(
            onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
            colors = colors, elevation = elevation, border = border,
            contentPadding = contentPadding, interactionSource = interactionSource, content = content
        )
    }
}

@Composable
fun OreAwareTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.ButtonDefaults.textShape,
    colors: ButtonColors = androidx.compose.material3.ButtonDefaults.textButtonColors(),
    elevation: androidx.compose.material3.ButtonElevation? = null,
    border: androidx.compose.foundation.BorderStroke? = null,
    contentPadding: PaddingValues = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isZynzOreTheme()) {
        OreButtonSurface(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            tone = OreTone.Gray,
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            minWidth = 48.dp,
            minHeight = 36.dp,
            content = content
        )
    } else {
        androidx.compose.material3.TextButton(
            onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
            colors = colors, elevation = elevation, border = border,
            contentPadding = contentPadding, interactionSource = interactionSource, content = content
        )
    }
}

@Composable
fun OreAwareOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.ButtonDefaults.outlinedShape,
    colors: ButtonColors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(),
    elevation: androidx.compose.material3.ButtonElevation? = null,
    border: androidx.compose.foundation.BorderStroke? = androidx.compose.material3.ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = androidx.compose.material3.ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isZynzOreTheme()) {
        OreButtonSurface(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            tone = OreTone.Gray,
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
            contentPadding = contentPadding,
            content = content
        )
    } else {
        androidx.compose.material3.OutlinedButton(
            onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
            colors = colors, elevation = elevation, border = border,
            contentPadding = contentPadding, interactionSource = interactionSource, content = content
        )
    }
}

/** Tombol menu mengambang (kotak bevel Ore, hijau saat menu terbuka) untuk editor kontrol. */
@Composable
fun OreMenuIconBall(opened: Boolean) {
    Box(
        modifier = Modifier
            .oreBevel(OreColors.Panel, OreColors.PanelLight, OreColors.Outline)
            .padding(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .oreBevel(
                    fill = if (opened) OreColors.Green else OreColors.PanelLight,
                    light = if (opened) OreColors.GreenLight else OreColors.Gray,
                    dark = if (opened) OreColors.GreenDark else OreColors.Outline,
                ),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.animation.Crossfade(opened) { state ->
                androidx.compose.material3.Icon(
                    modifier = Modifier.size(20.dp),
                    painter = androidx.compose.ui.res.painterResource(
                        if (state) com.movtery.zalithlauncher.R.drawable.ic_menu_open
                        else com.movtery.zalithlauncher.R.drawable.ic_menu
                    ),
                    tint = OreColors.Text,
                    contentDescription = null
                )
            }
        }
    }
}
