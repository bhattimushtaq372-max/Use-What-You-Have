package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

class GetStoredLanguageUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(): String = preferencesRepository.selectedLanguageCode
}
