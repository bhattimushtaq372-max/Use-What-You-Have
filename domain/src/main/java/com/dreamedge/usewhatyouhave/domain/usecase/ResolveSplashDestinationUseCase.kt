package com.dreamedge.usewhatyouhave.domain.usecase

import com.dreamedge.usewhatyouhave.domain.model.LaunchDestination
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository

/**
 * First launch walks onboarding; the run straight after it shows the notification
 * rationale once and never asks again. Everything else goes Home.
 */
class ResolveSplashDestinationUseCase(
    private val preferencesRepository: PreferencesRepository,
) {
    operator fun invoke(): LaunchDestination = when {
        // Language comes first: everything after it is copy the user has to read.
        !preferencesRepository.languageChosen -> LaunchDestination.LANGUAGE
        !preferencesRepository.onboardingCompleted -> LaunchDestination.ONBOARDING
        !preferencesRepository.notificationRationaleShown -> LaunchDestination.NOTIFICATION
        else -> LaunchDestination.HOME
    }
}
