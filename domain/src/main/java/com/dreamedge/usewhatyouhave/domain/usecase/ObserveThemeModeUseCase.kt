package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveThemeModeUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(): StateFlow<ThemeMode> = preferencesRepository.observeThemeMode()
}
