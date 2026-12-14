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

package com.movtery.zalithlauncher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R

/**
 * Zynz Launcher: palet dan tipografi yang dipindahkan 1:1 dari
 * Zynz-Launcher-Animated-UI-Complete.html (variabel CSS :root).
 */
object ZynzColors {
    val Lime = Color(0xFF77D34C)        // --lime
    val LimeDark = Color(0xFF4B9D32)    // --lime2
    val Ink = Color(0xFF17171D)         // --ink
    val Background = Color(0xFF101116)  // theme-color
    val Panel = Color(0xC71C1B25)       // --panel rgba(28,27,37,.78)
    val Line = Color(0x24FFFFFF)        // --line rgba(255,255,255,.14)
    val Muted = Color(0xFFC5C1CE)       // --muted
    val Gold = Color(0xFFE5CB92)        // badge audit
}

/** Monocraft untuk teks isi, Minecraft Fifty untuk tombol dan judul. */
val ZynzFont = FontFamily(Font(R.font.monocraft, FontWeight.Normal))
val ZynzButtonFont = FontFamily(Font(R.font.minecraft_fifty, FontWeight.Normal))

private val base = Typography()

val ZynzTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = ZynzButtonFont),
    displayMedium = base.displayMedium.copy(fontFamily = ZynzButtonFont),
    displaySmall = base.displaySmall.copy(fontFamily = ZynzButtonFont),
    headlineLarge = base.headlineLarge.copy(fontFamily = ZynzButtonFont),
    headlineMedium = base.headlineMedium.copy(fontFamily = ZynzButtonFont),
    headlineSmall = base.headlineSmall.copy(fontFamily = ZynzButtonFont),
    titleLarge = base.titleLarge.copy(fontFamily = ZynzButtonFont),
    titleMedium = base.titleMedium.copy(fontFamily = ZynzButtonFont),
    titleSmall = base.titleSmall.copy(fontFamily = ZynzButtonFont),
    bodyLarge = base.bodyLarge.copy(fontFamily = ZynzFont),
    bodyMedium = base.bodyMedium.copy(fontFamily = ZynzFont),
    bodySmall = base.bodySmall.copy(fontFamily = ZynzFont),
    labelLarge = base.labelLarge.copy(fontFamily = ZynzButtonFont),
    labelMedium = base.labelMedium.copy(fontFamily = ZynzButtonFont),
    labelSmall = base.labelSmall.copy(fontFamily = ZynzFont),
)

/** Sudut kecil ala blok Minecraft (HTML memakai border-radius 3px). */
val ZynzShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(5.dp),
    extraLarge = RoundedCornerShape(6.dp),
)

val zynzDark = darkColorScheme(
    primary = ZynzColors.Lime,
    onPrimary = Color(0xFF0B2100),
    primaryContainer = ZynzColors.LimeDark,
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = ZynzColors.Muted,
    onSecondary = Color(0xFF2F2E37),
    secondaryContainer = Color(0xFF3A3944),
    onSecondaryContainer = Color(0xFFE8E4F0),
    tertiary = ZynzColors.Gold,
    onTertiary = Color(0xFF3A2D05),
    tertiaryContainer = Color(0xFF55471F),
    onTertiaryContainer = Color(0xFFFFE9B8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = ZynzColors.Background,
    onBackground = Color(0xFFEEE8F4),
    surface = ZynzColors.Ink,
    onSurface = Color(0xFFEEE8F4),
    surfaceVariant = Color(0xFF2A2933),
    onSurfaceVariant = ZynzColors.Muted,
    outline = Color(0xFF8D8A97),
    outlineVariant = Color(0xFF3A3944),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFEEE8F4),
    inverseOnSurface = Color(0xFF2F2E37),
    inversePrimary = ZynzColors.LimeDark,
    surfaceDim = Color(0xFF101116),
    surfaceBright = Color(0xFF3A3944),
    surfaceContainerLowest = Color(0xFF0B0B0F),
    surfaceContainerLow = Color(0xFF17171D),
    surfaceContainer = Color(0xFF1C1B25),
    surfaceContainerHigh = Color(0xFF262530),
    surfaceContainerHighest = Color(0xFF31303B),
)

val zynzLight = lightColorScheme(
    primary = Color(0xFF2F7A1B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF77D34C),
    onPrimaryContainer = Color(0xFF0B2100),
    secondary = Color(0xFF5B5864),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2DEEA),
    onSecondaryContainer = Color(0xFF1C1B25),
    tertiary = Color(0xFF7A5F10),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = ZynzColors.Gold,
    onTertiaryContainer = Color(0xFF2A1F00),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F6FA),
    onBackground = Color(0xFF1C1B25),
    surface = Color(0xFFF7F6FA),
    onSurface = Color(0xFF1C1B25),
    surfaceVariant = Color(0xFFE5E1EC),
    onSurfaceVariant = Color(0xFF48464F),
    outline = Color(0xFF79767F),
    outlineVariant = Color(0xFFC9C5D0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F0F5),
    surfaceContainer = Color(0xFFECEAF0),
    surfaceContainerHigh = Color(0xFFE6E4EB),
    surfaceContainerHighest = Color(0xFFE0DEE6),
)
