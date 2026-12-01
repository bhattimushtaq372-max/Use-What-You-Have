package com.dreamedge.usewhatyouhave.presentation.screens.profile

import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.dreamedge.usewhatyouhave.data.export.ExportMyDataUseCase
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.StreakCalculator
import com.dreamedge.usewhatyouhave.domain.format.CurrencyCode
import com.dreamedge.usewhatyouhave.domain.format.UnitSystem
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.domain.repository.ChallengeRepository
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ScanRepository
import com.dreamedge.usewhatyouhave.work.DailyIdeaWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class ProfileUiState(
    val loading: Boolean = true,
    val displayName: String = "",
    val makerSince: String = "",
    val projectsMade: Int = 0,
    val favoritesCount: Int = 0,
    val streakDays: Int = 0,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val currency: CurrencyCode = CurrencyCode.INR,
    val units: UnitSystem = UnitSystem.METRIC,
    val reminderEnabled: Boolean = false,
    val reminderTimeLabel: String = "",
    /**
     * The user switched notifications off in system settings after enabling reminders
     * here. The preference is kept — it is still what they asked for — but the row has to
     * say the truth and the worker must not keep firing into nothing (CODE PRD §9).
     */
    val notificationsBlocked: Boolean = false,
)

class ProfileViewModel(
    private val context: android.content.Context,
    private val preferences: PreferencesRepository,
    private val itemRepository: ItemRepository,
    private val creationRepository: CreationRepository,
    private val favoriteRepository: FavoriteRepository,
    private val challengeRepository: ChallengeRepository,
    private val impactRepository: ImpactRepository,
    private val scanRepository: ScanRepository,
    private val exportMyData: ExportMyDataUseCase,
) : ViewModel() {

    private val notificationsBlocked = MutableStateFlow(false)

    val state: StateFlow<ProfileUiState> = combine(
        combine(
            preferences.observeDisplayName(),
            preferences.observeMakerSince(),
            preferences.observeThemeMode(),
        ) { name, since, theme -> Triple(name, since, theme) },
        combine(
            preferences.observeCurrency(),
            preferences.observeUnits(),
        ) { currency, units -> currency to units },
        combine(
            preferences.observeReminderEnabled(),
            preferences.observeReminderMinuteOfDay(),
        ) { enabled, minute -> enabled to minute },
        combine(
            creationRepository.observeCompletedCount(),
            favoriteRepository.observeIds(),
            impactRepository.observeActivityTimestamps(),
        ) { made, favorites, activity ->
            Triple(
                made,
                favorites.size,
                StreakCalculator.currentStreak(activity, System.currentTimeMillis()),
            )
        },
        notificationsBlocked,
    ) { (name, since, theme), (currency, units), (reminderOn, minute), (made, favorites, streak), blocked ->
        ProfileUiState(
            loading = false,
            displayName = name,
            makerSince = if (since > 0) MONTH_YEAR.format(Date(since)) else "",
            projectsMade = made,
            favoritesCount = favorites,
            streakDays = streak,
            themeMode = theme,
            currency = currency,
            units = units,
            reminderEnabled = reminderOn,
            reminderTimeLabel = "%02d:%02d".format(minute / 60, minute % 60),
            notificationsBlocked = blocked,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setCurrency(code: CurrencyCode) = viewModelScope.launch { preferences.setCurrency(code) }
    fun setUnits(system: UnitSystem) = viewModelScope.launch { preferences.setUnits(system) }
    /**
     * Called every time Profile resumes, because the user can revoke notifications from
     * system settings and come straight back — nothing tells the app that happened.
     */
    fun syncNotificationPermission(granted: Boolean) {
        notificationsBlocked.value = !granted
        if (!granted) DailyIdeaWorker.cancel(context)
    }

    /**
     * Turning the reminder off cancels the work rather than leaving it firing into
     * nothing (CODE PRD §9).
     */
    fun setReminder(enabled: Boolean) = viewModelScope.launch {
        preferences.setReminderEnabled(enabled)
        if (enabled) {
            DailyIdeaWorker.schedule(context, preferences.observeReminderMinuteOfDay().value)
        } else {
            DailyIdeaWorker.cancel(context)
        }
    }
    /**
     * The reminder's time of day. Rescheduling is not optional: WorkManager already holds a
     * request built from the old minute, so persisting alone would show the new time in
     * Settings while the notification kept arriving at the old one.
     */
    fun setReminderTime(minuteOfDay: Int) = viewModelScope.launch {
        preferences.setReminderMinuteOfDay(minuteOfDay)
        if (preferences.observeReminderEnabled().value) {
            DailyIdeaWorker.schedule(context, minuteOfDay)
        }
    }

    fun setDisplayName(name: String) = viewModelScope.launch { preferences.setDisplayName(name) }

    /**
     * Builds the export and hands back a chooser. The file is written to the app's own
     * cache and shared through our FileProvider — the destination is the user's choice
     * and nothing is uploaded by the app itself.
     */
    fun exportMyData(onReady: (Intent?) -> Unit) = viewModelScope.launch {
        onReady(exportMyData.invoke())
    }

    /** "Clear my items" — items and scans only. Creations and challenges survive. */
    fun clearItems() = viewModelScope.launch {
        itemRepository.clearOwned()
        scanRepository.clear()
    }

    /**
     * "Reset everything" — every table plus the preferences. Behind a typed confirm in the
     * UI; there is no undo and nothing is backed up anywhere.
     *
     * `onDone` fires only after the last write lands, so the funnel restarts against an
     * already-empty store — navigating first would race the wipe and let Home read stale
     * rows on the way out.
     */
    fun resetEverything(onDone: () -> Unit = {}) = viewModelScope.launch {
        itemRepository.clearOwned()
        scanRepository.clear()
        creationRepository.clear()
        favoriteRepository.clear()
        challengeRepository.clear()
        impactRepository.clear()
        preferences.clearAll()
        onDone()
    }

    private companion object {
        val MONTH_YEAR = SimpleDateFormat("MMM yyyy", Locale.getDefault())
    }
}
