package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Difficulty

/**
 * The "30 min · Easy" line under a project title, in the viewer's language.
 *
 * These two words used to be built in the ViewModels — the duration from
 * [UnitFormatter.duration]'s English defaults, the difficulty from
 * `Difficulty.name.lowercase()`. Both looked like formatting and were really untranslated
 * copy: `difficulty_easy` and `unit_minutes` shipped in all thirty locales and were never
 * read, so a project card said "30 min · Easy" in Urdu and in Japanese.
 *
 * A ViewModel cannot reach resources, so the state now carries the raw minutes and a string
 * id — the same shape `ChallengeRowUi.stateLabelRes` already uses — and the words are
 * resolved here, where the locale is known.
 */
@Composable
fun projectMeta(minutes: Int, @StringRes difficultyRes: Int): String =
    "${projectDuration(minutes)} · ${stringResource(difficultyRes)}"

/** Just the time part, for the places that show it on its own. */
@Composable
fun projectDuration(minutes: Int): String = DURATION_SHAPE.duration(
    minutes = minutes,
    minuteLabel = stringResource(R.string.unit_minutes),
    hourLabel = stringResource(R.string.unit_hours),
)

/** Which word names a difficulty. Kept beside the formatter so the mapping lives in one place. */
@StringRes
fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.MEDIUM -> R.string.difficulty_medium
    Difficulty.HARD -> R.string.difficulty_hard
}

/**
 * Duration needs neither a currency nor a unit system — it only decides where the hours
 * stop and the minutes start — so one shared instance is enough and the caller does not
 * have to thread the user's preferences through to get a time formatted.
 */
private val DURATION_SHAPE = UnitFormatter()
