package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * Bottom sheet: r28 top corners, a drag handle, capped at 560dp so it centres on a
 * tablet rather than stretching. `imePadding` is applied by the caller's content so a
 * sticky CTA rides above the keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun USheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = Radius.topR28,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim,
        dragHandle = { SheetHandle() },
        modifier = modifier.widthIn(max = Dimens.sheetMaxWidth),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s20)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = UwyhTheme.type.titleM,
                    color = UwyhTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s16))
            }
            content()
            Spacer(Modifier.height(Spacing.s24))
        }
    }
}

@Composable
private fun SheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.s12),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = 4.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.outline)
                .decorative(),
        )
    }
}

/**
 * The one dialog shape. Buttons stack full-width on compact, primary first — that is the
 * design's order, and it means the safe choice is the one under your thumb.
 */
@Composable
fun UDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String? = null,
    @DrawableRes icon: Int? = null,
    /** Destructive actions colour the *dismiss* text, never the primary button. */
    destructive: Boolean = false,
    /** Whether the primary button is available — a dialog that asks for input needs it. */
    confirmEnabled: Boolean = true,
    /**
     * Gates the *destructive* half. On this dialog the dismiss slot is the dangerous one
     * (see `destructive` above), so a typed confirm has to be able to hold it shut until
     * the word matches — CODE PRD §10.
     */
    dismissEnabled: Boolean = true,
    /**
     * Sits between the body and the buttons. For dialogs that ask for something rather
     * than only announce it, such as the rename field.
     */
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .widthIn(max = Dimens.sheetMaxWidth)
                .clip(Radius.r28)
                .background(MaterialTheme.colorScheme.surface)
                .padding(Spacing.s24),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            if (destructive) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = if (destructive) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.height(Spacing.s16))
            }

            Text(
                text = title,
                style = UwyhTheme.type.titleM,
                color = UwyhTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = body,
                style = UwyhTheme.type.bodyM,
                color = UwyhTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (content != null) {
                Spacer(Modifier.height(Spacing.s16))
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
            Spacer(Modifier.height(Spacing.s24))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                UPrimaryButton(text = confirmLabel, onClick = onConfirm, enabled = confirmEnabled)
                if (dismissLabel != null) {
                    UTextButton(
                        text = dismissLabel,
                        onClick = onDismiss,
                        enabled = dismissEnabled,
                        color = if (destructive) {
                            MaterialTheme.colorScheme.error
                        } else {
                            UwyhTheme.colors.textSecondary
                        },
                        modifier = Modifier.width(220.dp),
                    )
                }
            }
        }
    }
}
