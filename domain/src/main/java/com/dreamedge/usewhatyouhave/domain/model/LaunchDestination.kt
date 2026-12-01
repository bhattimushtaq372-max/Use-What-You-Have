package com.dreamedge.usewhatyouhave.domain.model

/**
 * Where Splash hands off to. The funnel is deterministic — first launch walks
 * onboarding then the notification rationale, every later launch goes straight Home.
 * There is no remote gating; nothing about this decision leaves the device.
 */
enum class LaunchDestination {
    LANGUAGE,
    ONBOARDING,
    NOTIFICATION,
    HOME,
}
