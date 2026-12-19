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

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.applyLanguage
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.findBestRAMAllocation
import com.movtery.zalithlauncher.setting.unit.AbstractSettingUnit
import com.movtery.zalithlauncher.ui.components.SimpleAlertDialog
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.theme.ZynzButtonFont
import com.movtery.zalithlauncher.ui.theme.ZynzFont

/*
 * Settings gaya Zynz (layar `settings` pada HTML: .zynz-settings-*).
 * Hanya sidebar kategori dan judul kategori. Baris pengaturan sendiri (switch, slider, list, input)
 * tetap komponen asli dan digayakan di `layouts/_SettingsCard.kt` saat tema ZYNZ.
 */

/** Satu kategori pengaturan. [code] ditampilkan di kanan judul, mis. /RENDERER. */
data class ZynzSettingsNav(
    val key: TitledNavKey,
    val glyph: String,
    @StringRes val title: Int,
    @StringRes val desc: Int,
    val code: String,
    val dividerBefore: Boolean = false,
)

/** Daftar kategori; tujuan navigasi sama dengan `settingItems` asli di SettingsScreen. */
val zynzSettingsNavItems = listOf(
    ZynzSettingsNav(NormalNavKey.Settings.Renderer, "▧", R.string.zynz_settings_renderer, R.string.zynz_settings_renderer_desc, "/RENDERER"),
    ZynzSettingsNav(NormalNavKey.Settings.Game, "▶", R.string.zynz_settings_game, R.string.zynz_settings_game_desc, "/GAME"),
    ZynzSettingsNav(NormalNavKey.Settings.Control, "⌗", R.string.zynz_settings_control, R.string.zynz_settings_control_desc, "/CONTROL"),
    ZynzSettingsNav(NormalNavKey.Settings.Gamepad, "◈", R.string.zynz_settings_gamepad, R.string.zynz_settings_gamepad_desc, "/GAMEPAD"),
    ZynzSettingsNav(NormalNavKey.Settings.Launcher, "⚙", R.string.zynz_settings_launcher, R.string.zynz_settings_launcher_desc, "/LAUNCHER"),
    ZynzSettingsNav(NormalNavKey.Settings.JavaManager, "☕", R.string.zynz_settings_java, R.string.zynz_settings_java_desc, "/JAVA", dividerBefore = true),
    ZynzSettingsNav(NormalNavKey.Settings.ControlManager, "▤", R.string.zynz_settings_control_manager, R.string.zynz_settings_control_manager_desc, "/CONTROL-MANAGER"),
    ZynzSettingsNav(NormalNavKey.Settings.AboutInfo, "ⓘ", R.string.zynz_settings_about, R.string.zynz_settings_about_desc, "/ABOUT", dividerBefore = true),
)

@Composable
fun ZynzSettingsSidebar(
    selected: TitledNavKey?,
    onSelect: (TitledNavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(5.dp)
    Column(
        modifier = modifier
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
            .width(224.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(Color(0xEB1C1C24))
            .border(BorderStroke(1.dp, Color(0x17FFFFFF)), shape)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ZynzSettingsSearch(onNavigate = onSelect)
        Text(
            stringResource(R.string.zynz_settings_categories),
            color = Color(0xFF858390), fontFamily = ZynzButtonFont, fontSize = 8.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        zynzSettingsNavItems.forEach { item ->
            if (item.dividerBefore) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .height(1.dp)
                        .background(Color(0x14FFFFFF))
                )
            }
            SettingsTab(item, active = selected == item.key, onClick = { onSelect(item.key) })
        }
        // .zynz-settings-sidebar-foot
        Spacer(Modifier.height(11.dp))
        Box(Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(1.dp).background(Color(0x14FFFFFF)))
        Column(Modifier.padding(start = 9.dp, top = 8.dp)) {
            Text(stringResource(R.string.zynz_settings_foot_title), color = Color(0xFF777583), fontFamily = ZynzFont, fontSize = 8.sp)
            Text(stringResource(R.string.zynz_settings_foot_line1), color = Color(0xFFAAA8B4), fontFamily = ZynzFont, fontSize = 8.sp)
            Text(stringResource(R.string.zynz_settings_foot_line2), color = Color(0xFFAAA8B4), fontFamily = ZynzFont, fontSize = 8.sp)
        }
    }
}

/** Header halaman Settings (.zynz-settings-header): eyebrow, judul, deskripsi dan tombol BACK TO HOME. */
@Composable
fun ZynzSettingsPageHeader(
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.zynz_settings_page_eyebrow),
                color = Color(0xFFA8DB86), fontFamily = ZynzButtonFont, fontSize = 9.sp,
            )
            Text(
                stringResource(R.string.zynz_settings_page_title),
                color = Color.White, fontFamily = ZynzFont, fontSize = 26.sp,
                modifier = Modifier.padding(top = 3.dp),
            )
            Text(
                stringResource(R.string.zynz_settings_page_desc),
                color = Color(0xFFAAA7B5), fontFamily = ZynzFont, fontSize = 10.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 5.dp),
            )
        }
        ZynzActionButton(text = stringResource(R.string.zynz_back_home), onClick = onBackHome)
    }
}

/** .zynz-action-button: hijau, bingkai tipis dan bayangan bawah 3px. */
@Composable
private fun ZynzActionButton(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(3.dp)
    Box(Modifier.height(40.dp).clickable(onClick = onClick)) {
        Box(Modifier.matchParentSize().padding(top = 3.dp).clip(shape).background(Color(0xFF23501B)))
        Box(
            modifier = Modifier
                .height(37.dp)
                .clip(shape)
                .background(Color(0xFF4A9333))
                .border(BorderStroke(1.dp, Color(0x33FFFFFF)), shape)
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = Color.White, fontFamily = ZynzButtonFont, fontSize = 11.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SettingsTab(item: ZynzSettingsNav, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(3.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(shape)
            .background(if (active) Color(0x334E8E33) else Color.Transparent)
            .border(BorderStroke(1.dp, if (active) Color(0x4084BE5F) else Color.Transparent), shape)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Garis lime di kiri untuk tab aktif (inset 3px #78b74d)
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(if (active) Color(0xFF78B74D) else Color.Transparent)
        )
        Text(
            item.glyph,
            color = Color(0xFF8CBA71), fontSize = 14.sp,
            modifier = Modifier.padding(start = 7.dp).width(19.dp),
        )
        Text(
            stringResource(item.title),
            color = if (active) Color(0xFFE8F5DE) else Color(0xFFBBB9C3),
            fontFamily = ZynzFont, fontSize = 10.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp),
        )
    }
}

/** Judul kategori (.zynz-category-heading): eyebrow, nama, deskripsi, dan kode di kanan. */
@Composable
fun ZynzSettingsHeading(
    selected: TitledNavKey?,
    modifier: Modifier = Modifier,
) {
    val item = zynzSettingsNavItems.firstOrNull { it.key == selected } ?: return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                stringResource(R.string.zynz_settings_eyebrow),
                color = Color(0xFFA8DB86), fontFamily = ZynzButtonFont, fontSize = 9.sp,
            )
            Text(
                stringResource(item.title),
                color = Color(0xFFF5F3F8), fontFamily = ZynzButtonFont, fontSize = 22.sp,
            )
            Text(
                stringResource(item.desc),
                color = Color(0xFFA5A2AF), fontFamily = ZynzFont, fontSize = 9.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                item.code,
                color = Color(0xFF686675), fontFamily = ZynzButtonFont, fontSize = 9.sp, maxLines = 1,
            )
            if (zynzResettableUnits(item.key) != null) {
                ZynzResetDefaults(item)
            }
        }
    }
}

/** Tombol RESET DEFAULTS (kategori saat ini saja) dengan dialog konfirmasi. */
@Composable
private fun ZynzResetDefaults(item: ZynzSettingsNav) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(3.dp)
    Text(
        stringResource(R.string.zynz_settings_reset_defaults),
        color = Color(0xFFE5CB92), fontFamily = ZynzButtonFont, fontSize = 8.sp, maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(Color(0x1FE5CB92))
            .border(BorderStroke(1.dp, Color(0x40E5CB92)), shape)
            .clickable { confirm = true }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
    if (confirm) {
        SimpleAlertDialog(
            title = stringResource(R.string.zynz_settings_reset_defaults),
            text = stringResource(R.string.zynz_settings_reset_message, stringResource(item.title)),
            confirmText = stringResource(R.string.generic_reset),
            onConfirm = {
                zynzResetCategory(context, item.key)
                confirm = false
            },
            onDismiss = { confirm = false },
        )
    }
}

/**
 * Pengaturan yang direset per kategori. Sengaja eksplisit: state internal (akun terpilih, folder game,
 * layout kontrol terpilih, dll.) tidak ikut direset.
 * @return null bila kategori tidak punya pengaturan global (Java, Control Manager, About).
 */
private fun zynzResettableUnits(key: TitledNavKey): List<AbstractSettingUnit<*>>? = when (key) {
    NormalNavKey.Settings.Renderer -> listOf<AbstractSettingUnit<*>>(
        RendererSettings.renderer, RendererSettings.sfpewPluginLayer, RendererSettings.sfpewRelaxedContext,
        RendererSettings.vulkanDriver, RendererSettings.graphicsApi, RendererSettings.resolutionRatio,
        RendererSettings.resolutionRule, RendererSettings.customResolutionWidth,
        RendererSettings.customResolutionHeight, RendererSettings.gameFullScreen,
        RendererSettings.sustainedPerformance, RendererSettings.requestMaxRefreshRate,
        RendererSettings.zinkPreferSystemDriver, RendererSettings.vsyncInZink, RendererSettings.dumpShaders,
    )
    NormalNavKey.Settings.Game -> listOf<AbstractSettingUnit<*>>(
        GameSettings.versionIsolation, GameSettings.skipGameIntegrityCheck, GameSettings.versionCustomInfo,
        GameSettings.javaRuntime, GameSettings.autoPickJavaRuntime, GameSettings.ramAllocation,
        GameSettings.jvmArgs, GameSettings.disableNativeLibPlugins, GameSettings.showLogAutomatic,
        GameSettings.logTextSize, GameSettings.logBufferFlushInterval,
    )
    NormalNavKey.Settings.Control -> listOf<AbstractSettingUnit<*>>(
        ControlSettings.physicalMouseMode, ControlSettings.physicalKeyImeCode, ControlSettings.hideMouse,
        ControlSettings.mouseSize, ControlSettings.arrowMouseHotspot, ControlSettings.linkMouseHotspot,
        ControlSettings.iBeamMouseHotspot, ControlSettings.crossHairMouseHotspot,
        ControlSettings.resizeNSMouseHotspot, ControlSettings.resizeEWMouseHotspot,
        ControlSettings.resizeAllMouseHotspot, ControlSettings.notAllowedMouseHotspot,
        ControlSettings.cursorSensitivity, ControlSettings.mouseCaptureSensitivity,
        ControlSettings.mouseControlMode, ControlSettings.mouseTouchBlockMode,
        ControlSettings.mouseLongPressDelay, ControlSettings.enableMouseClick,
        ControlSettings.sdlAutoShowIme, ControlSettings.imeMagnifierAutoShow,
        ControlSettings.gestureControl, ControlSettings.gestureTapMouseAction,
        ControlSettings.gestureLongPressMouseAction, ControlSettings.gestureLongPressDelay,
        ControlSettings.gyroscopeControl, ControlSettings.gyroscopeSensitivity,
        ControlSettings.gyroscopeSampleRate, ControlSettings.gyroscopeSmoothing,
        ControlSettings.gyroscopeSmoothingWindow, ControlSettings.gyroscopeInvertX,
        ControlSettings.gyroscopeInvertY,
    )
    NormalNavKey.Settings.Gamepad -> listOf<AbstractSettingUnit<*>>(
        ControlSettings.gamepadControl, ControlSettings.gamepadInputMode, ControlSettings.gamepadDeadZoneScale,
        ControlSettings.gamepadMappingConfig, ControlSettings.joystickControlMode,
        ControlSettings.gamepadCursorSensitivity, ControlSettings.gamepadCameraSensitivity,
    )
    NormalNavKey.Settings.Launcher -> listOf<AbstractSettingUnit<*>>(
        LauncherSettings.launcherColorTheme, LauncherSettings.launcherCustomColor,
        LauncherSettings.launcherCustomPaletteStyle, LauncherSettings.launcherDarkMode,
        LauncherSettings.launcherLanguage, LauncherSettings.launcherFullScreen,
        LauncherSettings.launcherFestivalEffects, LauncherSettings.launcherSwapAnimEnabled,
        LauncherSettings.launcherAnimateSpeedLevel, LauncherSettings.launcherActionMenuSide,
        LauncherSettings.launcherTaskMenuExpanded, LauncherSettings.launcherSmoothScroll, LauncherSettings.launcherBackgroundOpacity,
        LauncherSettings.videoBackgroundVolume, LauncherSettings.backgroundBlur,
        LauncherSettings.backgroundBlurType, LauncherSettings.launcherLogRetentionDays,
        LauncherSettings.gameDownloadSource, LauncherSettings.addonPlatformSource,
    )
    else -> null
}

private fun zynzResetCategory(context: Context, key: TitledNavKey) {
    zynzResettableUnits(key)?.forEach { it.reset() }
    if (key == NormalNavKey.Settings.Game) {
        //RAM default = null di registry; Zalith mengisinya dari perhitungan perangkat saat start
        GameSettings.ramAllocation.save(findBestRAMAllocation(context))
    }
    if (key == NormalNavKey.Settings.Launcher) {
        //Bahasa default kini English; terapkan ke AppCompat agar UI ikut berubah setelah reset
        applyLanguage(LauncherSettings.launcherLanguage.getValue())
    }
}

/** Entri indeks pencarian: judul dan ringkasan baris pengaturan asli per kategori. */
private data class ZynzSearchEntry(
    val key: TitledNavKey,
    @StringRes val title: Int,
    @StringRes val summary: Int? = null,
)

private val zynzSearchIndex = listOf(
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_global_renderer_title, R.string.settings_renderer_global_renderer_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_sfpew_plugin_layer_title, R.string.settings_renderer_sfpew_plugin_layer_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.renderer_config_sfpew_relaxed_context_title, R.string.renderer_config_sfpew_relaxed_context_desc),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_vulkan_driver_system_title, R.string.settings_renderer_vulkan_driver_system_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_global_vulkan_driver_title),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_game_graphics_api_title, R.string.settings_game_graphics_api_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_resolution_rule_title, R.string.settings_renderer_resolution_rule_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_resolution_scale_title, R.string.settings_renderer_resolution_scale_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_full_screen_title, R.string.settings_renderer_full_screen_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_sustained_performance_title, R.string.settings_renderer_sustained_performance_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_max_refresh_rate_title, R.string.settings_renderer_max_refresh_rate_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_vsync_in_zink_title, R.string.settings_renderer_vsync_in_zink_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Renderer, R.string.settings_renderer_shader_dump_title, R.string.settings_renderer_shader_dump_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_version_isolation_title, R.string.settings_game_version_isolation_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_skip_game_integrity_check_title, R.string.settings_game_skip_game_integrity_check_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_version_custom_info_title, R.string.settings_game_version_custom_info_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_java_runtime_title, R.string.settings_game_java_runtime_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_auto_pick_java_runtime_title, R.string.settings_game_auto_pick_java_runtime_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_native_lib_plugin_title, R.string.settings_game_native_lib_plugin_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_java_memory_title, R.string.settings_game_java_memory_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_jvm_args_title, R.string.settings_game_jvm_args_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_show_log_automatic_title, R.string.settings_game_show_log_automatic_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_log_text_size_title, R.string.settings_game_log_text_size_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Game, R.string.settings_game_log_buffer_flush_interval_title, R.string.settings_game_log_buffer_flush_interval_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_physical_mouse_mode_title, R.string.settings_control_mouse_physical_mouse_mode_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_arrow_title, R.string.settings_control_mouse_pointer_arrow_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_link_title, R.string.settings_control_mouse_pointer_link_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_ibeam_title, R.string.settings_control_mouse_pointer_ibeam_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_crosshair_title, R.string.settings_control_mouse_pointer_common_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_resize_ns_title, R.string.settings_control_mouse_pointer_resize_ns_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_resize_ew_title, R.string.settings_control_mouse_pointer_resize_ew_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_resize_all_title, R.string.settings_control_mouse_pointer_common_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_pointer_not_allowed_title, R.string.settings_control_mouse_pointer_not_allowed_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_size_title),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_hide_title, R.string.settings_control_mouse_hide_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_enable_click_title, R.string.settings_control_mouse_enable_click_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_control_mode_title, R.string.settings_control_mouse_control_mode_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_block_touch_title, R.string.settings_control_mouse_block_touch_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_sensitivity_title, R.string.settings_control_mouse_sensitivity_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_capture_sensitivity_title, R.string.settings_control_mouse_capture_sensitivity_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_mouse_long_press_delay_title, R.string.settings_control_mouse_long_press_delay_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gesture_control_title, R.string.settings_control_gesture_control_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gesture_tap_action_title, R.string.settings_control_gesture_tap_action_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gesture_long_press_action_title, R.string.settings_control_gesture_long_press_action_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gesture_long_press_delay_title, R.string.settings_control_mouse_long_press_delay_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_title, R.string.settings_control_gyroscope_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_sensitivity_title),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_sample_rate_title, R.string.settings_control_gyroscope_sample_rate_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_smoothing_title, R.string.settings_control_gyroscope_smoothing_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_smoothing_window_title, R.string.settings_control_gyroscope_smoothing_window_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_invert_x_title, R.string.settings_control_gyroscope_invert_x_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_gyroscope_invert_y_title, R.string.settings_control_gyroscope_invert_y_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Control, R.string.settings_control_physical_key_bind_ime_title, R.string.settings_control_physical_key_bind_ime_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_title, R.string.settings_gamepad_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_input_mode_title),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_remapping_reset_title, R.string.settings_gamepad_remapping_reset_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_deadzone_title, R.string.settings_gamepad_deadzone_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_cursor_sensitivity_title, R.string.settings_gamepad_cursor_sensitivity_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_camera_sensitivity_title, R.string.settings_gamepad_camera_sensitivity_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_joystick_mode_title, R.string.settings_gamepad_joystick_mode_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Gamepad, R.string.settings_gamepad_config_title, R.string.settings_gamepad_config_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_color_theme_title, R.string.settings_launcher_color_theme_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_dark_mode_title),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_festivals_effects_title, R.string.settings_launcher_festivals_effects_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_full_screen_title, R.string.settings_launcher_full_screen_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_background_opacity_title, R.string.settings_launcher_background_opacity_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_background_video_volume_title, R.string.settings_launcher_background_video_volume_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_title_blur, R.string.settings_launcher_background_blur_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_swap_anim_enabled_title, R.string.settings_launcher_swap_anim_enabled_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_animate_speed_title, R.string.settings_launcher_animate_speed_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_mirror_game_source_title),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_mirror_addon_platform_source_title),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_log_retention_days_title, R.string.settings_launcher_log_retention_days_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_log_share_title, R.string.settings_launcher_log_share_summary),
    ZynzSearchEntry(NormalNavKey.Settings.Launcher, R.string.settings_launcher_background_title, R.string.settings_launcher_background_summary),
)

/** SEARCH SETTINGS: cari judul/ringkasan pengaturan, ketuk hasil untuk membuka kategorinya. */
@Composable
private fun ZynzSettingsSearch(onNavigate: (TitledNavKey) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(3.dp)
    val results = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else zynzSearchIndex.filter { e ->
            context.getString(e.title).lowercase().contains(q) ||
                (e.summary?.let { context.getString(it).lowercase().contains(q) } == true)
        }.take(8)
    }

    Text(
        stringResource(R.string.zynz_settings_search_label),
        color = Color(0xFF858390), fontFamily = ZynzButtonFont, fontSize = 8.sp,
        modifier = Modifier.padding(start = 4.dp),
    )
    BasicTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontFamily = ZynzFont, fontSize = 10.sp),
        cursorBrush = SolidColor(Color(0xFF78B74D)),
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(shape)
            .background(Color(0xFF22212A))
            .border(BorderStroke(1.dp, Color(0x21FFFFFF)), shape),
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        stringResource(R.string.zynz_settings_search_hint),
                        color = Color(0xFF6E6C79), fontFamily = ZynzFont, fontSize = 10.sp, maxLines = 1,
                    )
                }
                inner()
            }
        },
    )
    if (query.isNotBlank()) {
        if (results.isEmpty()) {
            Text(
                stringResource(R.string.zynz_settings_search_empty),
                color = Color(0xFF858390), fontFamily = ZynzFont, fontSize = 9.sp,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 6.dp),
            )
        } else {
            results.forEach { e ->
                val category = zynzSettingsNavItems.firstOrNull { it.key == e.key }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable {
                            query = ""
                            onNavigate(e.key)
                        }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        stringResource(e.title),
                        color = Color(0xFFE8F5DE), fontFamily = ZynzFont, fontSize = 10.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (category != null) {
                        Text(
                            category.code,
                            color = Color(0xFF8CBA71), fontFamily = ZynzButtonFont, fontSize = 8.sp, maxLines = 1,
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .height(1.dp)
                .background(Color(0x14FFFFFF))
        )
    }
}
