package com.dreamedge.usewhatyouhave.presentation.navigation

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder
import com.dreamedge.usewhatyouhave.domain.model.LaunchDestination
import com.dreamedge.usewhatyouhave.domain.usecase.ResolveSplashDestinationUseCase

/**
 * Every navigation edge in the app, in one place, so screens take plain lambdas and stay
 * ignorant of the graph.
 *
 * Funnel hops clear the whole back stack — which is why every funnel screen must own a
 * `BackHandler`, or back would kill the app instead of stepping back a page.
 */
class AppDestinations(
    private val navController: NavController,
    private val resolveSplashDestination: ResolveSplashDestinationUseCase,
) {

    // --- funnel -------------------------------------------------------------------

    val afterSplash: () -> Unit = {
        val route = when (resolveSplashDestination()) {
            LaunchDestination.LANGUAGE -> Route.Language(firstRun = true)
            LaunchDestination.ONBOARDING -> Route.Onboarding
            LaunchDestination.NOTIFICATION -> Route.NotificationRationale
            LaunchDestination.HOME -> Route.Home
        }
        navigateClearingAll(route)
    }

    val afterLanguage: () -> Unit = { navigateClearingAll(Route.Onboarding) }
    val afterOnboarding: () -> Unit = { navigateClearingAll(Route.NotificationRationale) }
    val afterNotificationChoice: () -> Unit = { navigateClearingAll(Route.Home) }

    /**
     * "Reset everything" lands the user back at the start of the funnel — CODE PRD §10.
     * Language comes first, not Onboarding: the wipe took the stored language with it, so
     * asking again is the honest first question rather than defaulting to the device locale.
     */
    val afterReset: () -> Unit = { navigateClearingAll(Route.Language(firstRun = true)) }

    // --- bottom bar ---------------------------------------------------------------

    /** Root switches reuse the existing entry rather than stacking tabs. */
    fun switchTab(route: Route) = navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    // --- pushed routes ------------------------------------------------------------

    val toCombine: () -> Unit = { switchTab(Route.CombineSelect) }
    val toCombineLoading: () -> Unit = { push(Route.CombineLoading) }
    val toDiscover: () -> Unit = { switchTab(Route.Discover) }
    val toMyStuff: () -> Unit = { switchTab(Route.MyStuff) }
    val toProfile: () -> Unit = { switchTab(Route.Profile) }
    val toScan: () -> Unit = { push(Route.Scan) }
    val toScanReview: () -> Unit = { push(Route.ScanReview) }
    val toChallenges: () -> Unit = { push(Route.Challenges) }
    val toImpact: () -> Unit = { push(Route.Impact) }
    val toCreations: () -> Unit = { push(Route.Creations) }
    val toFavorites: () -> Unit = { push(Route.Favorites) }
    val toSurprise: () -> Unit = { push(Route.SurpriseMe) }
    val toZeroBuy: () -> Unit = { push(Route.ZeroBuy) }
    val toWhatIf: () -> Unit = { push(Route.WhatIf) }
    val toBeforeYouThrowIt: () -> Unit = { push(Route.BeforeYouThrowIt) }
    val toLanguage: () -> Unit = { push(Route.Language(firstRun = false)) }
    val toPrivacyPolicy: () -> Unit = { push(Route.PrivacyPolicy) }
    val toLicenses: () -> Unit = { push(Route.Licenses) }

    val toDiscoverList: (String) -> Unit = { filter -> push(Route.DiscoverList(filter)) }
    val toProject: (String) -> Unit = { id -> push(Route.ProjectDetails(id)) }
    val toGuide: (String) -> Unit = { id -> push(Route.CreationGuide(id)) }
    val toOneObject: (String) -> Unit = { id -> push(Route.OneObject(id)) }

    /** Finishing a guide replaces it, so back from Completion never re-enters the guide. */
    val toCompletion: (String) -> Unit = { id ->
        navController.navigate(Route.Completion(id)) {
            popUpTo(Route.CreationGuide(id)) { inclusive = true }
        }
    }

    /** Results replace the loading screen for the same reason. */
    val loadingToResults: () -> Unit = {
        navController.navigate(Route.CombineResults) {
            popUpTo(Route.CombineLoading) { inclusive = true }
        }
    }

    val back: () -> Unit = {
        if (navController.previousBackStackEntry != null) navController.popBackStack()
    }

    val backToHome: () -> Unit = { navigateClearingAll(Route.Home) }

    // --- plumbing -----------------------------------------------------------------

    private fun push(route: Route) {
        // Guard against a double tap firing two navigations from a screen mid-transition.
        if (isResumed()) navController.navigate(route)
    }

    private fun isResumed(): Boolean =
        navController.currentBackStackEntry?.lifecycle?.currentState
            ?.isAtLeast(Lifecycle.State.RESUMED) == true

    private fun navigateClearingAll(route: Route, extra: NavOptionsBuilder.() -> Unit = {}) {
        navController.navigate(route) {
            popUpTo<RootGraph> { inclusive = true }
            launchSingleTop = true
            extra()
        }
    }
}
