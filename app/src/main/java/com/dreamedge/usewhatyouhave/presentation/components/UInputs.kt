package com.dreamedge.usewhatyouhave.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * The one text input in the app. 52dp tall, `SurfaceVariant` fill, leading search glyph,
 * and a clear button once there is something to clear.
 */
@Composable
fun USearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: Int = UwyhIcons.Search,
    imeAction: ImeAction = ImeAction.Search,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    /** An action on the trailing edge — Discover hangs its filter toggle here. */
    trailingIcon: Int? = null,
    trailingContentDescription: String = "",
    onTrailingClick: (() -> Unit)? = null,
    /** Tints the trailing icon, so an active filter is visible without opening it. */
    trailingActive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(Radius.r16)
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, Radius.r16)
            .padding(horizontal = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Icon(
            painter = painterResource(leadingIcon),
            contentDescription = null,
            tint = UwyhTheme.colors.textTertiary,
            modifier = Modifier.size(20.dp),
        )

        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = UwyhTheme.type.bodyM,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = UwyhTheme.type.bodyM.copy(color = UwyhTheme.colors.textPrimary),
                cursorBrush = SolidColor(scheme.primary),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onAny = {
                        onImeAction?.invoke()
                        keyboard?.hide()
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier),
            )
        }

        if (value.isNotEmpty()) {
            UIconButton(
                icon = painterResource(UwyhIcons.Close),
                contentDescription = stringResource(R.string.action_close),
                onClick = { onValueChange("") },
                tint = UwyhTheme.colors.textTertiary,
                size = 40.dp,
                iconSize = 16.dp,
            )
        }

        if (trailingIcon != null && onTrailingClick != null) {
            UIconButton(
                icon = painterResource(trailingIcon),
                contentDescription = trailingContentDescription,
                onClick = onTrailingClick,
                tint = if (trailingActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    UwyhTheme.colors.textTertiary
                },
                size = 40.dp,
                iconSize = 18.dp,
            )
        }
    }
}

/** −/value/+ with 48dp targets on both controls. */
@Composable
fun UQuantityStepper(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = 99,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        UIconButton(
            icon = painterResource(UwyhIcons.Minus),
            contentDescription = stringResource(R.string.action_decrease),
            onClick = { if (value > min) onChange(value - 1) },
            tint = UwyhTheme.colors.textPrimary,
            background = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(
            text = value.toString(),
            style = UwyhTheme.type.titleM,
            color = UwyhTheme.colors.textPrimary,
            modifier = Modifier.widthIn(min = 40.dp),
            maxLines = 1,
        )
        UIconButton(
            icon = painterResource(UwyhIcons.Plus),
            contentDescription = stringResource(R.string.action_increase),
            onClick = { if (value < max) onChange(value + 1) },
            tint = MaterialTheme.colorScheme.onPrimary,
            background = MaterialTheme.colorScheme.primary,
        )
    }
}
