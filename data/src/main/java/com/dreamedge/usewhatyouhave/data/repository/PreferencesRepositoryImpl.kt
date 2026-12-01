package com.dreamedge.usewhatyouhave.data.repository

import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences
import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences.Defaults
import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences.Keys
import com.dreamedge.usewhatyouhave.domain.format.CurrencyCode
import com.dreamedge.usewhatyouhave.domain.format.UnitSystem
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * DataStore-backed settings.
 *
 * The interface exposes a few synchronous properties because the locale, the theme and
 * the splash funnel decision are all needed before the first frame is drawn, and a flow
 * cannot be awaited there. They are served from [snapshot], warmed once with a single
 * blocking read of a file that is a few hundred bytes — measured in single-digit
 * milliseconds, and it happens exactly once per process. Writes update the cache
 * immediately and persist in the background, so a read straight after a write is correct.
 */
internal class PreferencesRepositoryImpl(
    private val prefs: UwyhPreferences,
    private val scope: CoroutineScope,
) : PreferencesRepository {

    private class Snapshot(
        var languageCode: String,
        var languageName: String,
        var themeMode: ThemeMode,
        var languageChosen: Boolean,
        var onboardingCompleted: Boolean,
        var notificationRationaleShown: Boolean,
    )

    private val snapshot: Snapshot = runBlocking(Dispatchers.IO) {
        val p = prefs.data.first()
        Snapshot(
            languageCode = p[Keys.LANGUAGE_CODE] ?: Defaults.LANGUAGE_CODE,
            languageName = p[Keys.LANGUAGE_NAME] ?: Defaults.LANGUAGE_NAME,
            themeMode = p[Keys.THEME_MODE]?.let(::themeModeOf) ?: Defaults.THEME_MODE,
            languageChosen = p[Keys.LANGUAGE_CHOSEN] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            notificationRationaleShown = p[Keys.NOTIFICATION_RATIONALE_SHOWN] ?: false,
        )
    }

    init {
        // Stamp the first launch so Profile can say "Maker since Aug 2026".
        scope.launch {
            val existing = prefs.data.first()[Keys.MAKER_SINCE]
            if (existing == null) prefs.put(Keys.MAKER_SINCE, System.currentTimeMillis())
        }
    }

    // --- read-before-first-frame ---------------------------------------------------

    override var selectedLanguageCode: String
        get() = snapshot.languageCode
        set(value) {
            snapshot.languageCode = value
            scope.launch { prefs.put(Keys.LANGUAGE_CODE, value) }
        }

    override var selectedLanguageName: String
        get() = snapshot.languageName
        set(value) {
            snapshot.languageName = value
            scope.launch { prefs.put(Keys.LANGUAGE_NAME, value) }
        }

    override var themeMode: ThemeMode
        get() = snapshot.themeMode
        set(value) {
            snapshot.themeMode = value
            scope.launch { prefs.put(Keys.THEME_MODE, value.nightMode) }
        }

    override var languageChosen: Boolean
        get() = snapshot.languageChosen
        set(value) {
            snapshot.languageChosen = value
            scope.launch { prefs.put(Keys.LANGUAGE_CHOSEN, value) }
        }

    override var onboardingCompleted: Boolean
        get() = snapshot.onboardingCompleted
        set(value) {
            snapshot.onboardingCompleted = value
            scope.launch { prefs.put(Keys.ONBOARDING_COMPLETED, value) }
        }

    override var notificationRationaleShown: Boolean
        get() = snapshot.notificationRationaleShown
        set(value) {
            snapshot.notificationRationaleShown = value
            scope.launch { prefs.put(Keys.NOTIFICATION_RATIONALE_SHOWN, value) }
        }

    // --- reactive settings ---------------------------------------------------------

    private fun <T> stateOf(flow: Flow<T>, initial: T): StateFlow<T> =
        flow.stateIn(scope, SharingStarted.Eagerly, initial)

    override fun observeThemeMode(): StateFlow<ThemeMode> = stateOf(
        prefs.flowOf(Keys.THEME_MODE, Defaults.THEME_MODE.nightMode).map(::themeModeOf),
        snapshot.themeMode,
    )

    override fun observeCurrency(): StateFlow<CurrencyCode> = stateOf(
        prefs.flowOf(Keys.CURRENCY, Defaults.CURRENCY).map { name ->
            runCatching { CurrencyCode.valueOf(name) }.getOrDefault(CurrencyCode.INR)
        },
        CurrencyCode.INR,
    )

    override fun observeUnits(): StateFlow<UnitSystem> = stateOf(
        prefs.flowOf(Keys.UNITS, Defaults.UNITS).map { name ->
            runCatching { UnitSystem.valueOf(name) }.getOrDefault(UnitSystem.METRIC)
        },
        UnitSystem.METRIC,
    )

    override suspend fun setThemeMode(mode: ThemeMode) {
        snapshot.themeMode = mode
        prefs.put(Keys.THEME_MODE, mode.nightMode)
    }

    override suspend fun setCurrency(currency: CurrencyCode) = prefs.put(Keys.CURRENCY, currency.name)

    override suspend fun setUnits(units: UnitSystem) = prefs.put(Keys.UNITS, units.name)

    // --- daily idea reminder -------------------------------------------------------

    override fun observeReminderEnabled(): StateFlow<Boolean> =
        stateOf(prefs.flowOf(Keys.REMINDER_ENABLED, false), false)

    override fun observeReminderMinuteOfDay(): StateFlow<Int> = stateOf(
        prefs.flowOf(Keys.REMINDER_MINUTE_OF_DAY, Defaults.REMINDER_MINUTE_OF_DAY),
        Defaults.REMINDER_MINUTE_OF_DAY,
    )

    override suspend fun setReminderEnabled(enabled: Boolean) =
        prefs.put(Keys.REMINDER_ENABLED, enabled)

    override suspend fun setReminderMinuteOfDay(minuteOfDay: Int) =
        prefs.put(Keys.REMINDER_MINUTE_OF_DAY, minuteOfDay.coerceIn(0, 24 * 60 - 1))

    // --- zero buy mode -------------------------------------------------------------

    override fun observeZeroBuyEnabled(): StateFlow<Boolean> =
        stateOf(prefs.flowOf(Keys.ZERO_BUY_ENABLED, false), false)

    override suspend fun setZeroBuyEnabled(enabled: Boolean) =
        prefs.put(Keys.ZERO_BUY_ENABLED, enabled)

    // --- combine selection ---------------------------------------------------------

    override suspend fun combineSelection(): List<String> {
        val encoded = prefs.data.first()[Keys.COMBINE_SELECTION].orEmpty()
        return if (encoded.isBlank()) emptyList() else encoded.split(SELECTION_SEPARATOR)
    }

    override suspend fun setCombineSelection(ids: List<String>) =
        prefs.put(Keys.COMBINE_SELECTION, ids.joinToString(SELECTION_SEPARATOR))

    // --- display name --------------------------------------------------------------

    override fun observeDisplayName(): StateFlow<String> =
        stateOf(prefs.flowOf(Keys.DISPLAY_NAME, Defaults.DISPLAY_NAME), Defaults.DISPLAY_NAME)

    override suspend fun setDisplayName(name: String) =
        prefs.put(Keys.DISPLAY_NAME, name.ifBlank { Defaults.DISPLAY_NAME })

    override fun observeMakerSince(): StateFlow<Long> =
        stateOf(prefs.flowOf(Keys.MAKER_SINCE, 0L), 0L)

    // --- seeding -------------------------------------------------------------------

    override suspend fun seedVersion(): Int =
        prefs.data.first()[Keys.SEED_VERSION] ?: Defaults.SEED_VERSION

    override suspend fun setSeedVersion(version: Int) = prefs.put(Keys.SEED_VERSION, version)

    override suspend fun clearAll() {
        prefs.clear()
        snapshot.languageCode = Defaults.LANGUAGE_CODE
        snapshot.languageName = Defaults.LANGUAGE_NAME
        snapshot.themeMode = Defaults.THEME_MODE
        snapshot.languageChosen = false
        snapshot.onboardingCompleted = false
        snapshot.notificationRationaleShown = false
    }

    private fun themeModeOf(nightMode: Int): ThemeMode =
        ThemeMode.entries.firstOrNull { it.nightMode == nightMode } ?: Defaults.THEME_MODE

    private companion object {
        /** A newline cannot occur in a catalogue slug or a `usr_<uuid>`. */
        const val SELECTION_SEPARATOR = "\n"
    }
}
