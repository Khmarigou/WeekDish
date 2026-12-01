package com.khmarigou.weekdish.data.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.khmarigou.weekdish.domain.repository.AppLanguage
import com.khmarigou.weekdish.domain.repository.AppLanguageRepository

/**
 * Per-app language through AppCompat: the system stores it on Android 13+ (also editable in the
 * phone's settings), AppCompat stores it itself on older versions.
 */
class AppCompatLanguageRepository : AppLanguageRepository {

    override fun selectedLanguage(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return AppLanguage.SYSTEM
        val language = locales[0]?.language
        return AppLanguage.entries.firstOrNull { it.tag != null && it.tag == language } ?: AppLanguage.SYSTEM
    }

    override fun selectLanguage(language: AppLanguage) {
        val locales = language.tag?.let { LocaleListCompat.forLanguageTags(it) } ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
