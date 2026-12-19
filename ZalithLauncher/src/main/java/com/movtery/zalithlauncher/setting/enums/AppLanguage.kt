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

package com.movtery.zalithlauncher.setting.enums

import android.content.Context
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings

enum class AppLanguage(
    val tag: String,
    @param:StringRes val textRes: Int
) {
    //按语言代码字母顺序排序
    FOLLOW_SYSTEM("", R.string.generic_follow_system),
    ARABIC("ar", R.string.language_arabic),
    ENGLISH("en", R.string.language_english),
    SPANISH("es", R.string.language_spanish),
    FILIPINO("fil", R.string.language_filipino),
    INDONESIAN("id", R.string.language_indonesian),
    ITALIAN("it", R.string.language_italian),
    JAPANESE("ja", R.string.language_japanese),
    KOREAN("ko", R.string.language_korean),
    PORTUGUESE("pt", R.string.language_portuguese),
    BRAZILIAN_PORTUGUESE("pt-BR", R.string.language_brazilian_portuguese),
    RUSSIAN("ru", R.string.language_russian),
    THAI("th", R.string.language_thai),
    TURKISH("tr", R.string.language_turkish),
    UYGHUR("ug", R.string.language_uyghur),
    VIETNAMESE("vi", R.string.language_vietnamese),
    SIMPLIFIED_CHINESE("zh-CN", R.string.language_simplified_chinese),
    TRADITIONAL_CHINESE("zh-TW", R.string.language_traditional_chinese),
}

fun applyLanguage(language: AppLanguage) {
    val appLocale = if (language != AppLanguage.FOLLOW_SYSTEM) {
        LocaleListCompat.forLanguageTags(language.tag)
    } else {
        LocaleListCompat.getEmptyLocaleList()
    }
    AppCompatDelegate.setApplicationLocales(appLocale)
}

/**
 * English is the default launcher language. The first time this build runs, a launcher that is still
 * on "Follow system" (the old default) is switched to English once; after that the user's own choice
 * in Settings is never touched.
 */
fun applyDefaultEnglishOnce(context: Context) {
    val prefs = context.getSharedPreferences("zynz_boot", Context.MODE_PRIVATE)
    if (prefs.getBoolean("default_language_english", false)) return
    prefs.edit().putBoolean("default_language_english", true).apply()
    if (LauncherSettings.launcherLanguage.getValue() == AppLanguage.FOLLOW_SYSTEM) {
        LauncherSettings.launcherLanguage.save(AppLanguage.ENGLISH)
        applyLanguage(AppLanguage.ENGLISH)
    }
}
