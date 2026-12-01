package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

class GetThemeModeUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(): ThemeMode = preferencesRepository.themeMode
}
