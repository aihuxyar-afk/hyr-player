package org.uyghurai.hyrplayer.core.i18n

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    UYGHUR("ug", true),
    ARABIC("ar", true),
    ENGLISH("en", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UYGHUR
    }
}

object LocaleManager {
    const val DEFAULT_LANGUAGE = "ug"

    fun applyLanguage(language: AppLanguage) {
        val locales = LocaleListCompat.forLanguageTags(language.code)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun layoutDirectionFor(language: AppLanguage): LayoutDirection =
        if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
}
