package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

class SetThemeModeUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    suspend operator fun invoke(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)
}
