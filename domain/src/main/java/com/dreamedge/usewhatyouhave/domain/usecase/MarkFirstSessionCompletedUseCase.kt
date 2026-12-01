package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

/** Called when onboarding is finished or skipped — it is never shown again. */
class MarkFirstSessionCompletedUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke() {
        preferencesRepository.onboardingCompleted = true
    }
}
