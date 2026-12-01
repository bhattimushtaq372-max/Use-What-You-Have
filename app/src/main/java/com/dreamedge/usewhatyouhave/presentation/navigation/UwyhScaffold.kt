package com.dreamedge.usewhatyouhave.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.BottomBarItem
import com.dreamedge.usewhatyouhave.presentation.components.UBottomBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing

/**
 * Bottom-bar chrome for the tab roots.
 *
 * The bar consumes the navigation-bar inset itself, so scrollable content only has to add
 * `contentPadding.bottom = bottomBarHeight + s24` — which [tabContentPadding] returns —
 * and nothing ever sits under gesture nav.
 */
@Composable
fun UwyhTabScaffold(
    current: Route,
    destinations: AppDestinations,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val items = listOf(
        BottomBarItem(
            label = stringResource(R.string.home_title_tab),
            icon = UwyhIcons.Home,
            selected = current == Route.Home || current == Route.Challenges || current == Route.Impact,
            onClick = { destinations.switchTab(Route.Home) },
        ),
        BottomBarItem(
            label = stringResource(R.string.stuff_title),
            icon = UwyhIcons.Cube,
            selected = current == Route.MyStuff,
            onClick = { destinations.switchTab(Route.MyStuff) },
        ),
        BottomBarItem(
            label = stringResource(R.string.combine_tab),
            icon = UwyhIcons.Plus,
            selected = current == Route.CombineSelect,
            emphasised = true,
            onClick = { destinations.switchTab(Route.CombineSelect) },
        ),
        BottomBarItem(
            label = stringResource(R.string.discover_title),
            icon = UwyhIcons.Explore,
            selected = current == Route.Discover,
            onClick = { destinations.switchTab(Route.Discover) },
        ),
        BottomBarItem(
            label = stringResource(R.string.profile_tab),
            icon = UwyhIcons.Person,
            selected = current == Route.Profile ||
                current == Route.Creations ||
                current == Route.Favorites,
            onClick = { destinations.switchTab(Route.Profile) },
        ),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        content(tabContentPadding())

        // An opaque strip behind the status bar.
        //
        // `tabContentPadding` starts the list below the status bar, but content padding
        // does not stop a list scrolling *through* that region — so the greeting, and then
        // every card after it, slid up under the clock and battery icons and collided with
        // them. The strip means scrolled content disappears behind the status bar cleanly
        // instead of fighting it for the same pixels.
        Spacer(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background),
        )

        Column(modifier = Modifier.align(Alignment.BottomCenter)) {
            UBottomBar(items = items)
        }
    }
}

/**
 * Padding for a scrollable inside [UwyhTabScaffold]: status bar at the top, and enough at
 * the bottom to clear both the bar and the gesture inset.
 */
@Composable
fun tabContentPadding(extraBottom: androidx.compose.ui.unit.Dp = Spacing.s24): PaddingValues {
    val direction = LocalLayoutDirection.current
    val status = WindowInsets.statusBars.asPaddingValues()
    val nav = WindowInsets.navigationBars.asPaddingValues()
    return PaddingValues(
        start = status.calculateStartPadding(direction),
        end = status.calculateEndPadding(direction),
        top = status.calculateTopPadding() + Spacing.s8,
        bottom = nav.calculateBottomPadding() + Dimens.bottomBarHeight + extraBottom,
    )
}

/** Bottom padding for a screen with a sticky CTA bar but no tab bar. */
@Composable
fun stickyBarContentPadding(barHeight: androidx.compose.ui.unit.Dp = 96.dp): PaddingValues {
    val nav = WindowInsets.navigationBars.asPaddingValues()
    return PaddingValues(bottom = nav.calculateBottomPadding() + barHeight + Spacing.s24)
}
