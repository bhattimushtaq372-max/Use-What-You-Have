package com.dreamedge.usewhatyouhave.presentation.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.components.motionDuration
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import kotlinx.coroutines.launch

private data class OnboardingPage(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
    @param:DrawableRes val illustration: Int,
    @param:StringRes val illustrationDescription: Int,
)

private val pages = listOf(
    OnboardingPage(
        R.string.onb_1_title,
        R.string.onb_1_body,
        R.drawable.img_onb_jar,
        R.string.cd_onb_1,
    ),
    OnboardingPage(
        R.string.onb_2_title,
        R.string.onb_2_body,
        R.drawable.img_onb_crate,
        R.string.cd_onb_2,
    ),
    OnboardingPage(
        R.string.onb_3_title,
        R.string.onb_3_body,
        R.drawable.img_onb_desk,
        R.string.cd_onb_3,
    ),
)

/**
 * Three pages, skippable. This is a funnel screen — it clears the back stack on exit, so
 * it owns a [BackHandler]; without one, back would kill the app instead of stepping back
 * a page.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onSkip: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    BackHandler(enabled = true) {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onSkip()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.s24),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The artwork is a cut-out on transparency, so it sits directly on the
                // page — no card, no clip, no backdrop rectangle. It takes the slack and
                // never dictates the screen height, and `Fit` keeps the whole subject on
                // screen rather than cropping the top off a short device.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 200.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(page.illustration),
                        contentDescription = stringResource(page.illustrationDescription),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = Spacing.s12),
                    )
                }

                Text(
                    text = stringResource(page.titleRes),
                    style = UwyhTheme.type.displayM,
                    color = UwyhTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s12))
                Text(
                    text = stringResource(page.bodyRes),
                    style = UwyhTheme.type.bodyL,
                    color = UwyhTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s32))
            }
        }

        val isLast = pagerState.currentPage == pages.lastIndex

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s24, vertical = Spacing.s16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLast) {
                UTextButton(
                    text = stringResource(R.string.onb_skip),
                    onClick = onSkip,
                    color = UwyhTheme.colors.textSecondary,
                )
            }

            // "Page 2 of 3". The dots used to carry an empty contentDescription on the
            // assumption that the pager announces its own position; it does not do so
            // reliably, which left the only progress indicator on the screen silent. The
            // string for this was written and translated into every locale from the start.
            val pageLabel = stringResource(
                R.string.onb_page_indicator,
                pagerState.currentPage + 1,
                pages.size,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {
                        contentDescription = pageLabel
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { index ->
                    val active = index == pagerState.currentPage
                    val width by animateDpAsState(
                        targetValue = if (active) 22.dp else 8.dp,
                        animationSpec = tween(motionDuration(Motion.STD)),
                        label = "dot",
                    )
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = width, height = 8.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                }
                            )
                            .decorative(),
                    )
                }
            }

            UPrimaryButton(
                text = stringResource(if (isLast) R.string.onb_start else R.string.onb_next),
                onClick = {
                    if (isLast) {
                        onFinished()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.width(if (isLast) 200.dp else 140.dp),
            )
        }
    }
}
