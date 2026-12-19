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

package com.movtery.zalithlauncher.ui.screens.game.elements

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.enums.FpsDisplayMode
import com.movtery.zalithlauncher.ui.components.FloatingBall
import com.movtery.zalithlauncher.ui.screens.content.elements.MemoryPreview
import com.movtery.zalithlauncher.ui.screens.content.zynz.OreColors
import com.movtery.zalithlauncher.ui.screens.content.zynz.OreButtonStyle
import com.movtery.zalithlauncher.ui.screens.content.zynz.oreBevel
import com.movtery.zalithlauncher.ui.screens.content.zynz.oreButtonColors
import com.movtery.zalithlauncher.ui.screens.content.zynz.oreButtonFrame
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

@Composable
fun DraggableGameBall(
    position: Offset,
    onPositionChanged: (Offset) -> Unit,
    onSavePos: () -> Unit,
    gameFps: () -> Int?,
    fpsDisplayMode: FpsDisplayMode,
    fpsHistory: () -> List<Int>,
    fpsMax: () -> Int,
    fpsMin: () -> Int,
    showMemory: Boolean,
    opened: Boolean,
    alpha: Float = 1f,
    onClick: () -> Unit = {}
) {
    FloatingBall(
        modifier = Modifier.focusProperties {
            canFocus = false
        },
        position = position,
        onPositionChanged = onPositionChanged,
        onSavePos = onSavePos,
        onClick = onClick,
        alpha = alpha,
        color = Color.Transparent,
        contentColor = OreColors.Text,
        shape = RectangleShape
    ) {
        GameBallContent(
            gameFps = gameFps,
            fpsDisplayMode = fpsDisplayMode,
            fpsHistory = fpsHistory,
            fpsMax = fpsMax,
            fpsMin = fpsMin,
            showMemory = showMemory,
            opened = opened,
        )
    }
}

@Composable
private fun GameBallContent(
    gameFps: () -> Int?,
    fpsDisplayMode: FpsDisplayMode,
    fpsHistory: () -> List<Int>,
    fpsMax: () -> Int,
    fpsMin: () -> Int,
    showMemory: Boolean,
    opened: Boolean,
) {
    val fps = gameFps()
    val history = fpsHistory()
    val fpsMaxValue = fpsMax()
    val fpsMinValue = fpsMin()

    val showFps = remember(fps) { fps != null }
    val showStats = showFps || showMemory

    // Panel luar bergaya Ore UI (timbul, bingkai piksel)
    Row(
        modifier = Modifier
            .oreBevel(OreColors.Panel, OreColors.PanelLight, OreColors.Outline)
            .padding(5.dp)
            .animateContentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Tombol menu: abu-abu saat tertutup, hijau saat menu terbuka
        Box(
            modifier = Modifier
                .size(if (showStats) 28.dp else 34.dp)
                .oreButtonFrame(
                    oreButtonColors(if (opened) OreButtonStyle.Primary else OreButtonStyle.Secondary, pressed = false, enabled = true)
                ),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(opened) { state ->
                Icon(
                    modifier = Modifier.size(if (showStats) 16.dp else 20.dp),
                    painter = painterResource(
                        if (state) R.drawable.ic_menu_open else R.drawable.ic_menu
                    ),
                    tint = OreColors.Text,
                    contentDescription = null
                )
            }
        }

        AnimatedVisibility(
            visible = showStats,
            enter = expandIn(expandFrom = Alignment.CenterStart) + fadeIn(),
            exit = shrinkOut(shrinkTowards = Alignment.CenterStart) + fadeOut(),
        ) {
            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                //帧率显示
                if (showFps) {
                    if (fpsDisplayMode == FpsDisplayMode.CHART) {
                        Box(
                            modifier = Modifier
                                .oreBevel(OreColors.Inset, OreColors.PanelLight, OreColors.Panel, bevel = 1.dp, sunken = true)
                                .padding(4.dp)
                        ) {
                            MaterialTheme(
                                colorScheme = MaterialTheme.colorScheme.copy(primary = FpsGood),
                                shapes = MaterialTheme.shapes,
                                typography = MaterialTheme.typography
                            ) {
                                FpsChart(
                                    history = history,
                                    fpsMax = fpsMaxValue,
                                    fpsMin = fpsMinValue,
                                    squareShape = true,
                                    containerColor = Color.Transparent
                                )
                            }
                        }
                    } else {
                        val value = fps ?: 0
                        val tint = when {
                            value >= 50 -> FpsGood
                            value >= 30 -> OreColors.Gold
                            else -> FpsBad
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .oreBevel(OreColors.Inset, OreColors.PanelLight, OreColors.Panel, bevel = 1.dp, sunken = true)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "$value",
                                color = tint,
                                fontFamily = ZynzButtonFont,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "FPS",
                                color = OreColors.TextMuted,
                                fontFamily = ZynzFont,
                                fontSize = 8.sp
                            )
                        }
                    }
                }
                //内存显示
                if (showMemory) {
                    Box(
                        modifier = Modifier
                            .oreBevel(OreColors.Inset, OreColors.PanelLight, OreColors.Panel, bevel = 1.dp, sunken = true)
                            .padding(3.dp)
                    ) {
                        MemoryPreview(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 150.dp)
                                .fillMaxWidth(),
                            squareShape = true,
                            mainColor = OreColors.Green,
                            backgroundColor = OreColors.Inset,
                            textStyle = TextStyle(fontFamily = ZynzFont, fontSize = 9.sp),
                            textColorOnMemory = OreColors.Text,
                            textColorOnBackground = OreColors.TextMuted,
                            usedText = { usedMemory, totalMemory ->
                                "${usedMemory.toInt()}MB/${totalMemory.toInt()}MB"
                            }
                        )
                    }
                }
            }
        }
    }
}

private val FpsGood = Color(0xFF7BE35A)
private val FpsBad = Color(0xFFFF6B5E)
