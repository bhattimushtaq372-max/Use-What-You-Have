package com.dreamedge.usewhatyouhave.presentation.screens.notification

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * The in-app rationale, always shown *before* the system dialog so the purpose is in
 * plain language first (Play policy, and DESIGN PRD §6.3).
 *
 * Below API 33 there is no runtime permission to ask for, so the CTA reads "Turn on
 * reminders" and simply writes the preference. Either choice lands on Home — declining
 * costs the user nothing and is never re-asked here.
 */
@Composable
fun NotificationRationaleScreen(
    onDecision: (granted: Boolean) -> Unit,
) {
    // Back is equivalent to "Not now" — this screen clears the stack, so it needs its own
    // handler or back would exit the app.
    BackHandler { onDecision(false) }

    val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> onDecision(granted) },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.s24),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(Spacing.s24))
        // A cut-out on transparency, so it sits straight on the page with no backdrop
        // rectangle. `Fit` keeps the whole box on screen — this view scrolls, but the
        // artwork should never be the reason it has to.
        Image(
            painter = painterResource(R.drawable.img_notif_box),
            contentDescription = stringResource(R.string.cd_notif_box),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
        )
        Spacer(Modifier.height(Spacing.s24))

        val title = stringResource(R.string.notif_title)
        val highlight = stringResource(R.string.notif_title_highlight)
        Text(
            text = buildAnnotatedString {
                val index = title.indexOf(highlight)
                if (index < 0) {
                    append(title)
                } else {
                    append(title.substring(0, index))
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                        append(highlight)
                    }
                    append(title.substring(index + highlight.length))
                }
            },
            style = UwyhTheme.type.displayM,
            color = UwyhTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(Spacing.s12))
        Text(
            text = stringResource(R.string.notif_body),
            style = UwyhTheme.type.bodyM,
            color = UwyhTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(Spacing.s24))
        BenefitRow(R.drawable.ic_notif_idea, stringResource(R.string.notif_benefit_daily))
        Spacer(Modifier.height(Spacing.s8))
        BenefitRow(R.drawable.ic_notif_bell, stringResource(R.string.notif_benefit_challenge))
        Spacer(Modifier.height(Spacing.s8))
        BenefitRow(R.drawable.ic_notif_projects, stringResource(R.string.notif_benefit_projects))

        Spacer(Modifier.height(Spacing.s32))
        UPrimaryButton(
            text = stringResource(
                if (needsRuntimePermission) R.string.notif_allow else R.string.notif_allow_pre33
            ),
            onClick = {
                if (needsRuntimePermission) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    // Nothing to ask for; the preference is the whole decision.
                    onDecision(true)
                }
            },
            brush = UwyhTheme.gradients.cta,
        )
        Spacer(Modifier.height(Spacing.s8))
        UTextButton(
            text = stringResource(R.string.notif_not_now),
            onClick = { onDecision(false) },
            color = UwyhTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(Spacing.s24))
    }
}

/**
 * @param tile the design's own icon artwork — a gradient rounded-square with the glyph
 *   baked in, so it is drawn as an [Image], not tinted as an [Icon]. It is decorative:
 *   [text] beside it already says the same thing, and a screen reader announcing both
 *   would just repeat itself.
 */
@Composable
private fun BenefitRow(@DrawableRes tile: Int, text: String) {
    val colors = UwyhTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius.r18)
            .background(MaterialTheme.colorScheme.surface)
            .padding(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        Image(
            painter = painterResource(tile),
            contentDescription = null,
            modifier = Modifier.size(42.dp),
        )
        Text(
            text = text,
            style = UwyhTheme.type.bodyM,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.Check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
