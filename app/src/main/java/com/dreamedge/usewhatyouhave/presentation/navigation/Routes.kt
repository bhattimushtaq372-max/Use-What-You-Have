package com.dreamedge.usewhatyouhave.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
data object RootGraph

/**
 * Typed routes, one per screen in the design.
 *
 * The five [isBottomBarRoot] destinations keep the bottom bar; everything else is pushed
 * on top of a tab and hides it. Screen ids mirror the design prototype's own router so a
 * screen can be traced from the mock to the composable by name.
 */
sealed interface Route {

    // --- funnel -------------------------------------------------------------------

    @Serializable
    data object Splash : Route

    @Serializable
    data object Onboarding : Route

    /** In-app rationale, shown once, before any system permission dialog. */
    @Serializable
    data object NotificationRationale : Route

    // --- bottom bar roots ---------------------------------------------------------

    @Serializable
    data object Home : Route

    @Serializable
    data object MyStuff : Route

    @Serializable
    data object CombineSelect : Route

    @Serializable
    data object Discover : Route

    /**
     * The projects behind one Discover tile. [filter] is a [DiscoverCategory] or
     * [DiscoverCollection] enum name — the two share one screen because the only thing that
     * differs is which predicate picks the projects.
     */
    @Serializable
    data class DiscoverList(val filter: String) : Route

    @Serializable
    data object Profile : Route

    // --- combine ------------------------------------------------------------------

    @Serializable
    data object CombineLoading : Route

    @Serializable
    data object CombineResults : Route

    // --- scan ---------------------------------------------------------------------

    @Serializable
    data object Scan : Route

    @Serializable
    data object ScanReview : Route

    // --- projects -----------------------------------------------------------------

    @Serializable
    data class ProjectDetails(val projectId: String) : Route

    @Serializable
    data class CreationGuide(val projectId: String) : Route

    @Serializable
    data class Completion(val projectId: String) : Route

    @Serializable
    data object Creations : Route

    @Serializable
    data object Favorites : Route

    // --- challenges & impact ------------------------------------------------------

    @Serializable
    data object Challenges : Route

    @Serializable
    data object Impact : Route

    // --- special modes ------------------------------------------------------------

    @Serializable
    data object SurpriseMe : Route

    @Serializable
    data object ZeroBuy : Route

    @Serializable
    data object WhatIf : Route

    @Serializable
    data class OneObject(val itemId: String) : Route

    @Serializable
    data object BeforeYouThrowIt : Route

    // --- settings leaves ----------------------------------------------------------

    /**
     * @param firstRun the welcome step, which has no back button and moves the funnel on.
     *   From Settings it is an ordinary pushed screen that returns where it came from.
     */
    @Serializable
    data class Language(val firstRun: Boolean = false) : Route

    @Serializable
    data object PrivacyPolicy : Route

    @Serializable
    data object Licenses : Route
}

/** The five bottom-bar roots, in bar order. Combine is the elevated centre tab. */
val BottomBarRoots: List<Route> = listOf(
    Route.Home,
    Route.MyStuff,
    Route.CombineSelect,
    Route.Discover,
    Route.Profile,
)

/**
 * Which destinations keep the bottom bar. Mirrors the prototype's `showTabs`: the tab
 * bar stays visible on the roots plus the screens reached from Home and Profile that are
 * conceptually still "inside" a tab.
 */
val BarVisibleRoutes: Set<String> = setOf(
    Route.Home, Route.MyStuff, Route.Discover, Route.Profile,
    Route.Challenges, Route.Impact, Route.Creations, Route.Favorites,
).map { it.javaClass.name }.toSet()
