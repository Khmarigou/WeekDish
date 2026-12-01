package com.khmarigou.weekdish.domain.repository

/** Language of the interface: the device's, or one chosen in the settings. */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    FRENCH("fr"),
    ENGLISH("en")
}

interface AppLanguageRepository {
    fun selectedLanguage(): AppLanguage

    /** Applies [language] right away; the screens are recreated in that language. */
    fun selectLanguage(language: AppLanguage)
}
