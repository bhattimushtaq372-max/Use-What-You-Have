package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

/** True until the user has finished (or skipped) onboarding. */
class IsFirstSessionUseCase(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(): Boolean = !preferencesRepository.onboardingCompleted
}
