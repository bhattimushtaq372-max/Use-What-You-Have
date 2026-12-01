package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

class SaveSelectedLanguageUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(code: String, name: String) {
        preferencesRepository.selectedLanguageCode = code
        preferencesRepository.selectedLanguageName = name
    }
}
