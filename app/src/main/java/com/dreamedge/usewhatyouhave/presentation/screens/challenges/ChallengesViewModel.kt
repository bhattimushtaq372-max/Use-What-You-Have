package com.dreamedge.usewhatyouhave.presentation.screens.challenges

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.engine.AchievementRules
import com.dreamedge.usewhatyouhave.domain.engine.StreakCalculator
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.repository.ChallengeRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ChallengeRowUi(
    val id: String,
    val title: String,
    val description: String,
    /** How many days the challenge runs for; the row localises it. */
    val days: Int,
    /**
     * How many of the challenge's tasks are done, and how many there are. Raw, like [days]
     * — the row turns them into "3 / 8 tasks", which needs a resource and so cannot be
     * built here.
     */
    val tasksDone: Int,
    val taskCount: Int,
    val progress: Float,
    val colorIndex: Int,
    val iconKey: String,
    val joined: Boolean,
    val done: Boolean,
    @param:StringRes val stateLabelRes: Int,
)

@Immutable
data class AchievementUi(
    val id: String,
    val title: String,
    val iconKey: String,
    val colorIndex: Int,
    val unlocked: Boolean,
)

/** One square in the week strip. */
enum class DayState { DONE, MISSED, TODAY, UPCOMING }

@Immutable
data class WeekDayUi(
    /** Short weekday name in the viewer's language, from their calendar. */
    val label: String,
    val dayOfMonth: Int,
    val state: DayState,
)

/**
 * Today's tip, and the project it came from.
 *
 * Every bundled project carries a hand-written `tip`, and none of them was ever shown
 * anywhere: the card had one sentence hardcoded into the layout, the same one forever. A
 * tip that never changes is decoration. This picks one by the date, so it is the same all
 * day for everyone and different tomorrow, and tapping it opens the project it belongs to.
 */
@Immutable
data class DailyTipUi(
    val text: String,
    val projectId: String,
    val projectTitle: String,
)

@Immutable
data class ChallengesUiState(
    val loading: Boolean = true,
    val streakDays: Int = 0,
    val dayOfActive: Int = 0,
    val daysOfActive: Int = 0,
    val activeProgress: Float = 0f,
    val purchasesAvoided: Int = 0,
    val moneyKept: String = "",
    val wasteAvoided: String = "",
    val challenges: ImmutableList<ChallengeRowUi> = persistentListOf(),
    val achievements: ImmutableList<AchievementUi> = persistentListOf(),
    /** This calendar week, in the viewer's own week order. Always seven entries. */
    val week: ImmutableList<WeekDayUi> = persistentListOf(),
    val dailyTip: DailyTipUi? = null,
)

class ChallengesViewModel(
    private val challengeRepository: ChallengeRepository,
    impactRepository: ImpactRepository,
    preferencesRepository: PreferencesRepository,
    projectRepository: ProjectRepository,
) : ViewModel() {

    /**
     * Emits the current local day, and again the moment it rolls over.
     *
     * Without it "daily" only meant "whatever day it was when some other flow last
     * emitted": the tip and the week strip both read the clock inside the combine block,
     * so a phone left on this screen overnight would still be showing yesterday's tip with
     * yesterday's square marked as today. Nothing else here emits on a timer.
     */
    private val dayTicker: Flow<Long> = flow {
        while (true) {
            val now = System.currentTimeMillis()
            val zone = TimeZone.getDefault()
            val today = StreakCalculator.dayOf(now, zone)
            emit(today)
            // Local midnight, converted back to an instant. Re-read per tick so a
            // daylight-saving change lands on the right hour rather than an hour out.
            val nextMidnight = (today + 1) * MILLIS_PER_DAY - zone.getOffset(now)
            delay((nextMidnight - now).coerceAtLeast(MIN_TICK_MILLIS))
        }
    }

    val state: StateFlow<ChallengesUiState> = combine(
        challengeRepository.observeAll(),
        challengeRepository.observeAchievements(),
        impactRepository.observeAll(),
        combine(
            preferencesRepository.observeCurrency(),
            preferencesRepository.observeUnits(),
        ) { c, u -> UnitFormatter(c, u) },
        // Paired rather than passed separately: `combine` tops out at five typed sources
        // and the formatter already spends one on a nested combine.
        combine(projectRepository.observeAll(), dayTicker) { p, _ -> p },
    ) { challenges, achievements, events, formatter, projects ->
        val active = challenges.firstOrNull { it.isJoined && !it.isComplete }

        // Consecutive days with activity. Summing daysDone across every challenge, as
        // this used to, counted the same calendar day once per challenge and never
        // dropped when the user stopped showing up.
        val streak = StreakCalculator.currentStreak(
            events.map { it.at },
            System.currentTimeMillis(),
        )

        // Nothing in the app ever called unlockAchievement, so all five badges read
        // "Locked" no matter what the user had done. Evaluated here because this is the
        // one place holding the whole impact history and the streak at once; the DAO's
        // update is `WHERE unlockedAt IS NULL`, so re-running it is a no-op and the flow
        // settles after a single write.
        val earned = AchievementRules.earned(events, streak)
        achievements.filter { !it.isUnlocked && it.id in earned }.forEach { badge ->
            viewModelScope.launch { challengeRepository.unlockAchievement(badge.id) }
        }

        ChallengesUiState(
            loading = false,
            streakDays = streak,
            // With nothing joined the hero read "Day 0 of 0" over "You've unlocked the
            // 0 Day Champion badge" — a division that was never guarded. The band is about
            // the streak the header already names, so with no active challenge it tracks
            // the streak badge instead of an absent challenge.
            dayOfActive = active?.daysDone?.size ?: streak,
            daysOfActive = active?.days ?: STREAK_BADGE_DAYS,
            activeProgress = active?.progress()
                ?: (streak.toFloat() / STREAK_BADGE_DAYS).coerceIn(0f, 1f),
            purchasesAvoided = events.count { it.savedMinor > 0 },
            moneyKept = formatter.money(events.sumOf { it.savedMinor }),
            wasteAvoided = formatter.mass(events.sumOf { it.wasteGrams }),
            challenges = challenges.map { challenge ->
                ChallengeRowUi(
                    id = challenge.id,
                    title = challenge.title,
                    description = challenge.description,
                    // Was "${days} · ${taskCount}" — two bare numbers, built in the
                    // ViewModel with no access to resources, so it could never be
                    // translated and read as "14 · 8" on screen. The row already shows the
                    // task ratio under the bar, so this line carries the length.
                    days = challenge.days,
                    tasksDone = challenge.daysDone.size,
                    taskCount = challenge.taskCount,
                    progress = challenge.progress(),
                    colorIndex = challenge.colorIndex,
                    iconKey = challenge.iconKey,
                    joined = challenge.isJoined,
                    done = challenge.isComplete,
                    stateLabelRes = when {
                        challenge.isComplete -> R.string.challenges_state_done
                        challenge.isJoined -> R.string.challenges_state_active
                        else -> R.string.challenges_state_new
                    },
                )
            }.toImmutableList(),
            achievements = achievements.map { badge ->
                AchievementUi(
                    id = badge.id,
                    title = badge.title,
                    iconKey = badge.iconKey,
                    colorIndex = badge.colorIndex,
                    unlocked = badge.isUnlocked,
                )
            }.toImmutableList(),
            week = buildWeek(events.map { it.at }),
            dailyTip = pickTip(projects),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChallengesUiState())

    /**
     * The current calendar week, in the viewer's own order.
     *
     * `firstDayOfWeek` comes from their locale, so the strip starts on Monday in Karachi
     * and on Sunday in Chicago rather than either one being hardcoded — and the weekday
     * names come from the same calendar, so they need no translation of ours.
     */
    private fun buildWeek(activity: List<Long>): ImmutableList<WeekDayUi> {
        val zone = TimeZone.getDefault()
        val active = StreakCalculator.activeDays(activity, zone)
        val today = StreakCalculator.dayOf(System.currentTimeMillis(), zone)

        val calendar = Calendar.getInstance(zone)
        // Wind back to the first day of this week.
        val offsetIntoWeek = (calendar.get(Calendar.DAY_OF_WEEK) - calendar.firstDayOfWeek + 7) % 7
        calendar.add(Calendar.DAY_OF_YEAR, -offsetIntoWeek)

        return (0 until DAYS_IN_WEEK).map { index ->
            val day = today - offsetIntoWeek + index
            val ui = WeekDayUi(
                label = calendar.getDisplayName(
                    Calendar.DAY_OF_WEEK,
                    Calendar.SHORT,
                    Locale.getDefault(),
                ) ?: "",
                dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
                state = when {
                    day > today -> DayState.UPCOMING
                    day == today -> if (day in active) DayState.DONE else DayState.TODAY
                    day in active -> DayState.DONE
                    else -> DayState.MISSED
                },
            )
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            ui
        }.toImmutableList()
    }

    /**
     * Today's tip. Seeded by the date so it holds for the whole day and moves on tomorrow —
     * the same trick [com.dreamedge.usewhatyouhave.work.DailyIdeaWorker] uses, and for the
     * same reason: a "daily" thing that changes on every recomposition is not daily.
     */
    private fun pickTip(projects: List<Project>): DailyTipUi? {
        // Sorted by id, not left in the order the query returned. `observeAll` is a plain
        // `SELECT * FROM projects` with no ORDER BY, and SQLite promises nothing about row
        // order there — it usually gives rowid order, but a re-seed reassigns every rowid
        // and a different query plan would reshuffle the lot. Indexing into an unordered
        // list would have made "today's tip" differ between two phones on the same day and
        // shift under the user after a content update.
        val withTips = projects.filter { !it.tip.isNullOrBlank() }.sortedBy { it.id }
        if (withTips.isEmpty()) return null
        val day = StreakCalculator.dayOf(System.currentTimeMillis())
        val project = withTips[(day.mod(withTips.size.toLong())).toInt()]
        return DailyTipUi(
            text = project.tip.orEmpty(),
            projectId = project.id,
            projectTitle = project.title,
        )
    }

    fun join(id: String) = viewModelScope.launch { challengeRepository.join(id) }

    private companion object {
        /** The badge the hero counts towards when no challenge is joined. */
        const val STREAK_BADGE_DAYS = 7
        const val DAYS_IN_WEEK = 7
        const val MILLIS_PER_DAY = 86_400_000L
        /** Floor on the wait, so a clock jump can never spin the ticker. */
        const val MIN_TICK_MILLIS = 1_000L
    }
}
