package com.dreamedge.usewhatyouhave.presentation.screens.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.BuildConfig
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.format.CurrencyCode
import com.dreamedge.usewhatyouhave.domain.format.UnitSystem
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.presentation.components.MonogramAvatar
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.SparkleShape
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USheet
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun ProfileScreen(
    contentPadding: PaddingValues,
    onCreations: () -> Unit,
    onFavorites: () -> Unit,
    onChallenges: () -> Unit,
    onLanguage: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onLicenses: () -> Unit,
    /** Called once the wipe has finished, to restart the funnel (CODE PRD §10). */
    onReset: () -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Re-checked on every resume: revoking notifications happens in system settings, and
    // the app is never told — it just comes back to the foreground.
    LifecycleResumeEffect(Unit) {
        viewModel.syncNotificationPermission(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                // Below 33 there is no runtime permission; the channel switch is the gate.
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        )
        onPauseOrDispose { }
    }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var renameDraft by rememberSaveable { mutableStateOf("") }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    if (renaming) {
        val commitRename = {
            viewModel.setDisplayName(renameDraft.trim())
            renaming = false
        }
        UDialog(
            title = stringResource(R.string.profile_rename),
            body = stringResource(R.string.profile_rename_body),
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = commitRename,
            // A blank name would leave the hero and Home's greeting with nothing in them.
            confirmEnabled = renameDraft.isNotBlank(),
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { renaming = false },
            icon = UwyhIcons.Person,
            content = {
                USearchField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    placeholder = stringResource(R.string.profile_rename_placeholder),
                    leadingIcon = UwyhIcons.Person,
                    imeAction = ImeAction.Done,
                    onImeAction = { if (renameDraft.isNotBlank()) commitRename() },
                )
            },
        )
    }

    val onExport: () -> Unit = {
        viewModel.exportMyData { chooser ->
            if (chooser == null) {
                Toast.makeText(context, R.string.settings_export_failed, Toast.LENGTH_LONG).show()
            } else {
                runCatching { context.startActivity(chooser) }.onFailure {
                    Toast.makeText(context, R.string.scan_no_link_app, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    if (confirmClear) {
        TypedConfirmDialog(
            title = stringResource(R.string.dialog_clear_items_title),
            body = stringResource(R.string.dialog_clear_items_body),
            actionLabel = stringResource(R.string.settings_clear_items),
            onCancel = { confirmClear = false },
            onConfirmed = {
                confirmClear = false
                viewModel.clearItems()
            },
        )
    }

    if (pickingTime) {
        ReminderTimeSheet(
            currentLabel = state.reminderTimeLabel,
            onDismiss = { pickingTime = false },
            onPick = { minuteOfDay ->
                viewModel.setReminderTime(minuteOfDay)
                pickingTime = false
            },
        )
    }

    if (confirmReset) {
        TypedConfirmDialog(
            title = stringResource(R.string.dialog_reset_title),
            body = stringResource(R.string.dialog_reset_body),
            actionLabel = stringResource(R.string.settings_reset),
            onCancel = { confirmReset = false },
            onConfirmed = {
                confirmReset = false
                // The wipe clears the first-session flag too, so onboarding is genuinely
                // first-run again rather than a screen we merely navigated to.
                viewModel.resetEverything(onDone = onReset)
            },
        )
    }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
        modifier = Modifier.padding(horizontal = Spacing.s20),
    ) {
        item("hero") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(Radius.r18)
                    .background(UwyhTheme.colors.profileHero),
            ) {
                // The design scatters three sparks across the top-right of the hero.
                Sparkle(size = 8.dp, x = (-18).dp, y = 12.dp)
                Sparkle(size = 6.dp, x = (-52).dp, y = 34.dp)
                Sparkle(size = 5.dp, x = (-80).dp, y = 8.dp)

                Row(
                    modifier = Modifier.padding(Spacing.s16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonogramAvatar(seed = state.displayName, size = 68.dp)
                    Spacer(Modifier.size(Spacing.s12))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = state.displayName,
                            style = UwyhTheme.type.titleL,
                            color = UwyhTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.profile_maker_since, state.makerSince),
                            style = UwyhTheme.type.bodyS,
                            color = UwyhTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.size(Spacing.s8))
                    UIconButton(
                        icon = painterResource(UwyhIcons.Pencil),
                        contentDescription = stringResource(R.string.profile_rename),
                        onClick = {
                            renameDraft = state.displayName
                            renaming = true
                        },
                        tint = UwyhTheme.colors.textSecondary,
                        background = MaterialTheme.colorScheme.surfaceVariant,
                        size = 38.dp,
                        iconSize = 16.dp,
                    )
                }
            }
        }

        if (!state.reminderEnabled) {
            item("reminder-banner") {
                UBanner(
                    text = stringResource(R.string.profile_reminders_off_body),
                    title = stringResource(R.string.profile_reminders_off),
                    icon = UwyhIcons.Bell,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    actionLabel = stringResource(R.string.profile_turn_on),
                    onAction = { viewModel.setReminder(true) },
                )
            }
        }

        item("stats") {
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                ProfileStatCard(
                    value = state.projectsMade.toString(),
                    label = stringResource(R.string.profile_stat_made),
                    sub = stringResource(R.string.profile_stat_made_sub),
                    icon = UwyhIcons.Cube,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = onCreations,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                ProfileStatCard(
                    value = state.favoritesCount.toString(),
                    label = stringResource(R.string.profile_stat_saved),
                    sub = stringResource(R.string.profile_stat_saved_sub),
                    icon = UwyhIcons.Bookmark,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onClick = onFavorites,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                ProfileStatCard(
                    value = state.streakDays.toString(),
                    label = stringResource(R.string.profile_stat_streak),
                    sub = stringResource(R.string.profile_stat_streak_sub),
                    icon = UwyhIcons.Flame,
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = onChallenges,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }

        item("shortcuts") {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                ShortcutCard(
                    label = stringResource(R.string.creations_title),
                    icon = UwyhIcons.Grid,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onCreations,
                    modifier = Modifier.weight(1f),
                )
                ShortcutCard(
                    label = stringResource(R.string.favorites_title),
                    icon = UwyhIcons.HeartFilled,
                    tint = UwyhTheme.colors.accent,
                    onClick = onFavorites,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item("preferences") {
            SettingsGroup(stringResource(R.string.settings_preferences)) {
                SettingsRow(
                    icon = UwyhIcons.Theme,
                    label = stringResource(R.string.settings_theme),
                    value = stringResource(
                        when (state.themeMode) {
                            ThemeMode.LIGHT -> R.string.settings_theme_light
                            ThemeMode.DARK -> R.string.settings_theme_dark
                            ThemeMode.SYSTEM -> R.string.settings_theme_system
                        }
                    ),
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        // Cycles rather than opening a sheet — one tap, three states.
                        viewModel.setTheme(
                            when (state.themeMode) {
                                ThemeMode.DARK -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.SYSTEM
                                ThemeMode.SYSTEM -> ThemeMode.DARK
                            }
                        )
                    },
                )
                SettingsRow(
                    icon = UwyhIcons.Globe,
                    label = stringResource(R.string.settings_language),
                    value = "",
                    iconTint = UwyhTheme.colors.info,
                    onClick = onLanguage,
                )
                SettingsRow(
                    icon = UwyhIcons.Ruler,
                    label = stringResource(R.string.settings_units),
                    value = stringResource(
                        if (state.units == UnitSystem.METRIC) {
                            R.string.units_metric
                        } else {
                            R.string.units_imperial
                        }
                    ),
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    onClick = {
                        viewModel.setUnits(
                            if (state.units == UnitSystem.METRIC) {
                                UnitSystem.IMPERIAL
                            } else {
                                UnitSystem.METRIC
                            }
                        )
                    },
                )
                SettingsRow(
                    icon = UwyhIcons.Currency,
                    label = stringResource(R.string.settings_currency),
                    value = state.currency.label,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    showDivider = false,
                    onClick = {
                        viewModel.setCurrency(
                            if (state.currency == CurrencyCode.INR) {
                                CurrencyCode.GBP
                            } else {
                                CurrencyCode.INR
                            }
                        )
                    },
                )
            }
        }

        item("reminders") {
            SettingsGroup(stringResource(R.string.settings_reminders)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .padding(horizontal = Spacing.s12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsIcon(UwyhIcons.Bell)
                    Spacer(Modifier.size(Spacing.s12))
                    Text(
                        text = stringResource(R.string.settings_daily_idea),
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Tapping the time opens the picker. Only when the reminder is actually
                    // on: offering to choose a time for something switched off, or blocked
                    // by the OS, would be a control that changes nothing the user can see.
                    val canPickTime = state.reminderEnabled && !state.notificationsBlocked
                    Text(
                        text = when {
                            state.notificationsBlocked -> stringResource(R.string.settings_reminder_blocked)
                            state.reminderEnabled ->
                                stringResource(R.string.settings_reminder_on, state.reminderTimeLabel)
                            else -> stringResource(R.string.settings_reminder_off)
                        },
                        style = UwyhTheme.type.labelS,
                        color = when {
                            state.notificationsBlocked -> MaterialTheme.colorScheme.error
                            canPickTime -> MaterialTheme.colorScheme.primary
                            else -> UwyhTheme.colors.textTertiary
                        },
                        maxLines = 1,
                        modifier = Modifier
                            .clip(Radius.rFull)
                            .then(
                                if (canPickTime) {
                                    Modifier.clickable { pickingTime = true }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = Spacing.s8, vertical = Spacing.s6),
                    )
                    Spacer(Modifier.size(Spacing.s8))
                    if (state.notificationsBlocked) {
                        // The switch is a lie once the OS has the last word, so it is
                        // replaced by the only action that can actually change anything.
                        UTextButton(
                            text = stringResource(R.string.dialog_open_settings),
                            onClick = {
                                com.dreamedge.usewhatyouhave.coreUtils.core.openAppSettings(context)
                            },
                        )
                    } else {
                        Switch(
                            checked = state.reminderEnabled,
                            onCheckedChange = viewModel::setReminder,
                        )
                    }
                }
            }
        }

        item("data") {
            Column {
                // The "fully offline" banner used to sit here. It was removed on request,
                // and so was the "No account · Fully offline" line in the hero — the claim
                // is still made in full on the Privacy policy screen below.
                SettingsGroup(stringResource(R.string.settings_my_data)) {
                    SettingsRow(
                        icon = UwyhIcons.Download,
                        label = stringResource(R.string.settings_export),
                        value = stringResource(R.string.settings_export_value),
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        onClick = onExport,
                    )
                    SettingsRow(
                        icon = UwyhIcons.Trash,
                        label = stringResource(R.string.settings_clear_items),
                        value = "",
                        destructive = true,
                        onClick = { confirmClear = true },
                    )
                    SettingsRow(
                        icon = UwyhIcons.Refresh,
                        label = stringResource(R.string.settings_reset),
                        value = "",
                        destructive = true,
                        showDivider = false,
                        onClick = { confirmReset = true },
                    )
                }
            }
        }

        item("about") {
            SettingsGroup(stringResource(R.string.settings_about)) {
                SettingsRow(
                    icon = UwyhIcons.Shield,
                    label = stringResource(R.string.settings_privacy),
                    value = "",
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onPrivacyPolicy,
                )
                SettingsRow(
                    icon = UwyhIcons.Code,
                    label = stringResource(R.string.settings_licenses),
                    value = "",
                    iconTint = UwyhTheme.colors.info,
                    onClick = onLicenses,
                )
                SettingsRow(
                    icon = UwyhIcons.Info,
                    label = stringResource(R.string.settings_version),
                    value = BuildConfig.VERSION_NAME,
                    iconTint = UwyhTheme.colors.accentFor(5),
                    showDivider = false,
                    onClick = null,
                )
            }
        }
    }
}

/**
 * CODE PRD §10 puts both wipes behind a *typed* confirm, not a two-button one: the user has
 * to write the action's own name before the destructive button unlocks. Nothing here is
 * recoverable — no account, no cloud backup, `allowBackup="false"` — so a mis-tap has to be
 * impossible rather than merely unlikely.
 *
 * The comparison is case- and whitespace-insensitive against the localized label, so a
 * Hindi or Arabic user types their own words, not an English keyword.
 */
@Composable
private fun TypedConfirmDialog(
    title: String,
    body: String,
    actionLabel: String,
    onCancel: () -> Unit,
    onConfirmed: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    val matches = typed.trim().equals(actionLabel.trim(), ignoreCase = true)

    UDialog(
        title = title,
        body = body,
        confirmLabel = stringResource(R.string.dialog_keep_everything),
        onConfirm = onCancel,
        dismissLabel = actionLabel,
        onDismiss = { if (matches) onConfirmed() },
        dismissEnabled = matches,
        icon = UwyhIcons.Trash,
        destructive = true,
        content = {
            Text(
                text = stringResource(R.string.dialog_type_to_confirm, actionLabel),
                style = UwyhTheme.type.labelS,
                color = UwyhTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.s8),
            )
            USearchField(
                value = typed,
                onValueChange = { typed = it },
                placeholder = actionLabel,
                leadingIcon = UwyhIcons.Trash,
                imeAction = ImeAction.Done,
                onImeAction = { if (matches) onConfirmed() },
            )
        },
    )
}

/** One of the three sparks scattered over the hero. Offsets are from the top-end corner. */
@Composable
private fun BoxScope.Sparkle(size: Dp, x: Dp, y: Dp) {
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = x, y = y)
            .size(size)
            .clip(SparkleShape)
            .background(MaterialTheme.colorScheme.primary)
            .decorative(),
    )
}

/**
 * A profile stat. Not the same shape as Home's: here the figure and its glyph share the
 * top row and the card is tinted with the stat's own colour, because these three are
 * navigation — each one opens the screen it counts.
 */
@Composable
private fun ProfileStatCard(
    value: String,
    label: String,
    sub: String,
    icon: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = UwyhTheme.colors.isDark

    UCard(
        modifier = modifier,
        // A 10% tint of the accent all but vanishes on a white background, which left the
        // three cards reading as loose text instead of a row of tiles. The light theme
        // needs a stronger fill and a softer edge than the dark one, not the same numbers.
        background = accent.copy(alpha = if (isDark) 0.12f else 0.16f),
        border = accent.copy(alpha = if (isDark) 0.30f else 0.22f),
        contentPadding = Spacing.s12,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            // Centred, not top-aligned: the number is much taller than the 28dp icon pill,
            // so Top left the pill floating above the digits.
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value,
                style = UwyhTheme.type.numericS,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(accent.copy(alpha = if (isDark) 0.20f else 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.height(Spacing.s6))
        Text(
            text = label,
            style = UwyhTheme.type.labelS.copy(fontWeight = FontWeight.Bold),
            color = UwyhTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = sub,
            style = UwyhTheme.type.labelXS,
            color = UwyhTheme.colors.textTertiary,
            // Exactly two lines in every card. One card wrapping to two while the others
            // took one was what made the row look uneven — the tallest stretched all three
            // via IntrinsicSize.Max and the short ones ended up with dead space underneath.
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Picks the daily reminder's time of day.
 *
 * `setReminderMinuteOfDay` existed on the repository and its implementation from the start,
 * but nothing ever called it — the row showed a time it gave no way to change, so the
 * reminder was pinned to its default for the life of the install.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeSheet(
    currentLabel: String,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    // The label is the only form the time reaches the screen in; parsing it back beats
    // threading the raw minute through the whole state for one sheet.
    val parts = currentLabel.split(":")
    val state = rememberTimePickerState(
        initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9,
        initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0,
        is24Hour = DateFormat.is24HourFormat(LocalContext.current),
    )

    USheet(onDismiss = onDismiss, title = stringResource(R.string.settings_daily_idea)) {
        TimePicker(
            state = state,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(Spacing.s16))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
            USecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            UPrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onPick(state.hour * 60 + state.minute) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** "My Creations" / "Favourites" — a short labelled card, not a full-height button. */
@Composable
private fun ShortcutCard(
    label: String,
    icon: Int,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    UCard(
        modifier = modifier.heightIn(min = 50.dp),
        shape = Radius.r14,
        contentPadding = Spacing.s8,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.size(Spacing.s8))
            Text(
                text = label,
                style = UwyhTheme.type.titleXS,
                color = UwyhTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column {
        Text(
            text = title,
            style = UwyhTheme.type.eyebrow,
            color = UwyhTheme.colors.textTertiary,
            modifier = Modifier.padding(start = Spacing.s4, bottom = Spacing.s8),
            maxLines = 1,
        )
        UCard(contentPadding = 0.dp, content = content)
    }
}

/**
 * @param iconTint the design gives every row its own glyph colour on a shared neutral
 *   tile, which is what makes a long settings list scannable. Defaults to the secondary
 *   text colour so a row without an opinion still looks deliberate.
 * @param showDivider false on the last row of a group — the card's own edge closes it.
 */
@Composable
private fun SettingsRow(
    icon: Int,
    label: String,
    value: String,
    onClick: (() -> Unit)?,
    iconTint: Color? = null,
    destructive: Boolean = false,
    showDivider: Boolean = true,
) {
    val labelColor = if (destructive) {
        MaterialTheme.colorScheme.error
    } else {
        UwyhTheme.colors.textPrimary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon, destructive, iconTint)
        Spacer(Modifier.size(Spacing.s12))
        Text(
            text = label,
            style = UwyhTheme.type.bodyM,
            color = labelColor,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = UwyhTheme.type.labelS,
                color = UwyhTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            Spacer(Modifier.size(Spacing.s8))
            Icon(
                painter = painterResource(UwyhIcons.ChevronRight),
                contentDescription = null,
                tint = UwyhTheme.colors.textTertiary,
                modifier = Modifier.size(14.dp),
            )
        }
    }

    if (showDivider) {
        HorizontalDivider(
            thickness = Dimens.dividerThickness,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun SettingsIcon(icon: Int, destructive: Boolean = false, iconTint: Color? = null) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(Radius.r12)
            // One neutral tile for every row; only the glyph carries the row's colour.
            .background(
                if (destructive) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = when {
                destructive -> MaterialTheme.colorScheme.error
                iconTint != null -> iconTint
                else -> UwyhTheme.colors.textSecondary
            },
            modifier = Modifier.size(18.dp),
        )
    }
}
