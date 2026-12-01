package com.dreamedge.usewhatyouhave.domain.repository

import com.dreamedge.usewhatyouhave.domain.format.CurrencyCode
import com.dreamedge.usewhatyouhave.domain.format.UnitSystem
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Local settings. Everything here lives on the device and nothing is ever uploaded.
 *
 * The synchronous properties are the handful of values the app must read before the
 * first frame — locale and theme are applied in `Application.onCreate`, and the splash
 * funnel decision cannot wait for a flow to emit. They are served from a snapshot the
 * implementation warms once at startup. Everything reactive is exposed as a [StateFlow].
 */
interface PreferencesRepository {

    // --- read-before-first-frame ---------------------------------------------------

    var selectedLanguageCode: String
    var selectedLanguageName: String
    var themeMode: ThemeMode

    /** True once the user has walked (or skipped) the three onboarding pages. */
    /**
     * Whether the user has been through the language step. Distinct from having a stored
     * language code — the code is filled in from the device locale on first run, so it is
     * never blank and cannot tell us whether anyone was actually asked.
     */
    var languageChosen: Boolean

    var onboardingCompleted: Boolean

    /** The notification rationale is offered exactly once; Settings can re-offer it. */
    var notificationRationaleShown: Boolean

    // --- reactive settings ---------------------------------------------------------

    fun observeThemeMode(): StateFlow<ThemeMode>
    fun observeCurrency(): StateFlow<CurrencyCode>
    fun observeUnits(): StateFlow<UnitSystem>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setCurrency(currency: CurrencyCode)
    suspend fun setUnits(units: UnitSystem)

    // --- daily idea reminder -------------------------------------------------------

    fun observeReminderEnabled(): StateFlow<Boolean>

    /** Minutes past midnight, local time. Default 18:00. */
    fun observeReminderMinuteOfDay(): StateFlow<Int>

    suspend fun setReminderEnabled(enabled: Boolean)
    suspend fun setReminderMinuteOfDay(minuteOfDay: Int)

    // --- zero buy mode -------------------------------------------------------------

    fun observeZeroBuyEnabled(): StateFlow<Boolean>
    suspend fun setZeroBuyEnabled(enabled: Boolean)

    /**
     * The item ids picked on Combine, in the order they were picked.
     *
     * Persisted rather than held in memory because CODE PRD §7 and §13 require the combine
     * selection to survive process death, not merely navigation — an app killed in the
     * background while the user was halfway through choosing must come back to the same
     * five things, not an empty screen.
     *
     * A suspending one-shot read, not a `StateFlow` like the settings above: those are
     * `stateIn(Eagerly)` and hand back their placeholder until DataStore has been off disk
     * and back, which for a read that happens once at startup means always reading the
     * placeholder. Same shape as [seedVersion], for the same reason.
     */
    suspend fun combineSelection(): List<String>
    suspend fun setCombineSelection(ids: List<String>)

    // --- display name --------------------------------------------------------------

    fun observeDisplayName(): StateFlow<String>
    suspend fun setDisplayName(name: String)

    /** Millis of the first launch — drives "Maker since Aug 2026". */
    fun observeMakerSince(): StateFlow<Long>

    // --- seeding -------------------------------------------------------------------

    /**
     * Bumped whenever the bundled catalogue changes so a content update re-seeds
     * projects **without touching the user's own items**.
     */
    suspend fun seedVersion(): Int
    suspend fun setSeedVersion(version: Int)

    /** Wipes every preference. Used by "Reset everything". */
    suspend fun clearAll()
}
