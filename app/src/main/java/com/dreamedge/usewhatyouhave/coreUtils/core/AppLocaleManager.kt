package com.dreamedge.usewhatyouhave.coreUtils.core

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.dreamedge.usewhatyouhave.domain.usecase.GetStoredLanguageUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.SaveSelectedLanguageUseCase
import java.util.Locale

class AppLocaleManager(
    private val getStoredLanguage: GetStoredLanguageUseCase,
    private val saveSelectedLanguage: SaveSelectedLanguageUseCase,
) {

    fun applyStoredLocale() {
        val languageCode = resolveLanguageCode()
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(languageCode)
        )
    }

    fun updateLanguage(languageCode: String) {
        val resolvedLanguage = AppLanguageModel.entries.firstOrNull {
            it.languageAbbr == languageCode
        }
        val resolvedCode = resolvedLanguage?.languageAbbr ?: DEFAULT_LANGUAGE_CODE
        val resolvedName = resolvedLanguage?.languageName ?: DEFAULT_LANGUAGE_NAME

        persistLanguage(resolvedCode, resolvedName)

        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(resolvedCode)
        )
    }

    private fun resolveLanguageCode(): String {
        val storedLanguageCode = getStoredLanguage().trim()
        if (storedLanguageCode.isNotBlank()) {
            return storedLanguageCode
        }

        val deviceLanguageCode = Locale.getDefault().language.substringBefore("-")
        val selectedLanguage = AppLanguageModel.entries.firstOrNull { language ->
            language.languageAbbr == deviceLanguageCode
        }

        val fallbackLanguageCode = selectedLanguage?.languageAbbr ?: DEFAULT_LANGUAGE_CODE
        val fallbackLanguageName = selectedLanguage?.languageName ?: DEFAULT_LANGUAGE_NAME
        persistLanguage(fallbackLanguageCode, fallbackLanguageName)
        return fallbackLanguageCode
    }

    private fun persistLanguage(code: String, name: String) {
        saveSelectedLanguage(code, name)
    }

    private companion object {
        const val DEFAULT_LANGUAGE_CODE = "en"
        const val DEFAULT_LANGUAGE_NAME = "English"
    }
}