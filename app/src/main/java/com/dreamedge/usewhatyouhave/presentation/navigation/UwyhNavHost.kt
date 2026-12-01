package com.dreamedge.usewhatyouhave.presentation.navigation

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.usecase.MarkFirstSessionCompletedUseCase
import com.dreamedge.usewhatyouhave.domain.usecase.ResolveSplashDestinationUseCase
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.coreUtils.core.AppLocaleManager
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.motionDuration
import com.dreamedge.usewhatyouhave.presentation.screens.settings.LanguageScreen
import com.dreamedge.usewhatyouhave.presentation.util.decodePickedImage
import com.dreamedge.usewhatyouhave.presentation.screens.settings.LicensesScreen
import com.dreamedge.usewhatyouhave.presentation.screens.settings.PrivacyPolicyScreen
import com.dreamedge.usewhatyouhave.presentation.screens.combine.CombineLoadingScreen
import com.dreamedge.usewhatyouhave.presentation.screens.combine.CombineResultsScreen
import com.dreamedge.usewhatyouhave.presentation.screens.combine.CombineSelectScreen
import com.dreamedge.usewhatyouhave.presentation.screens.combine.CombineViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.challenges.ChallengesScreen
import com.dreamedge.usewhatyouhave.presentation.screens.discover.DiscoverListScreen
import com.dreamedge.usewhatyouhave.presentation.screens.discover.DiscoverScreen
import com.dreamedge.usewhatyouhave.presentation.screens.home.HomeScreen
import com.dreamedge.usewhatyouhave.presentation.screens.impact.ImpactScreen
import com.dreamedge.usewhatyouhave.presentation.screens.library.CreationsScreen
import com.dreamedge.usewhatyouhave.presentation.screens.library.FavoritesScreen
import com.dreamedge.usewhatyouhave.presentation.screens.library.LibraryViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.modes.BeforeYouThrowItScreen
import com.dreamedge.usewhatyouhave.presentation.screens.modes.ModesViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.modes.OneObjectScreen
import com.dreamedge.usewhatyouhave.presentation.screens.modes.SurpriseScreen
import com.dreamedge.usewhatyouhave.presentation.screens.modes.WhatIfScreen
import com.dreamedge.usewhatyouhave.presentation.screens.modes.ZeroBuyScreen
import com.dreamedge.usewhatyouhave.presentation.screens.profile.ProfileScreen
import com.dreamedge.usewhatyouhave.presentation.screens.scan.ScanReviewScreen
import com.dreamedge.usewhatyouhave.presentation.screens.scan.ScanScreen
import com.dreamedge.usewhatyouhave.presentation.screens.scan.ScanViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.AddItemFlow
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.AddItemViewModel
import com.dreamedge.usewhatyouhave.presentation.screens.project.CompletionScreen
import com.dreamedge.usewhatyouhave.presentation.screens.project.CreationGuideScreen
import com.dreamedge.usewhatyouhave.presentation.screens.project.ProjectDetailsScreen
import com.dreamedge.usewhatyouhave.presentation.screens.notification.NotificationRationaleScreen
import com.dreamedge.usewhatyouhave.presentation.screens.onboarding.OnboardingScreen
import com.dreamedge.usewhatyouhave.presentation.screens.splash.SplashScreen
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.MyStuffScreen
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * One NavHost, typed routes, one back stack.
 *
 * Screen transitions follow the design: enter is fade-in plus a 12dp slide-up, exit is
 * fade-out plus a slight scale-down. Durations run through [motionDuration] so
 * "Remove animations" genuinely stops them.
 */
@Composable
fun UwyhNavHost(
    navController: NavHostController,
    resolveSplashDestination: ResolveSplashDestinationUseCase = koinInject(),
    markOnboardingDone: MarkFirstSessionCompletedUseCase = koinInject(),
    preferences: PreferencesRepository = koinInject(),
    localeManager: AppLocaleManager = koinInject(),
) {
    val destinations = remember(navController, resolveSplashDestination) {
        AppDestinations(
            navController = navController,
            resolveSplashDestination = resolveSplashDestination,
        )
    }
    val scope = rememberCoroutineScope()

    // Hoisted above the graph: the Combine selection, loading and results screens are one
    // flow over one selection, so they share a single ViewModel rather than three.
    val combineViewModel: CombineViewModel = koinViewModel()

    // Creations and Favourites are two views of the same joined data.
    val libraryViewModel: LibraryViewModel = koinViewModel()

    // All five special modes ask the engine the same question, so they share one VM.
    val modesViewModel: ModesViewModel = koinViewModel()

    val addItemViewModel: AddItemViewModel = koinViewModel()

    // Shared by the viewfinder and the review screen — one scan session, one detector.
    val scanViewModel: ScanViewModel = koinViewModel()

    // Drives the exit dialog's "You have N unfinished ideas waiting."
    val libraryState by libraryViewModel.creations.collectAsStateWithLifecycle()
    val unfinishedCount = libraryState.inProgress.size

    val slide = with(LocalDensity.current) { 12.dp.roundToPx() }
    val slow = motionDuration(Motion.SLOW)

    NavHost(
        navController = navController,
        startDestination = Route.Splash,
        route = RootGraph::class,
        enterTransition = { fadeIn(tween(slow)) + slideInVertically(tween(slow)) { slide } },
        exitTransition = { fadeOut(tween(slow)) + scaleOut(tween(slow), targetScale = 0.98f) },
    ) {
        composable<Route.Splash> {
            SplashScreen(onFinished = destinations.afterSplash)
        }

        composable<Route.Onboarding> {
            OnboardingScreen(
                onFinished = {
                    markOnboardingDone()
                    destinations.afterOnboarding()
                },
                onSkip = {
                    markOnboardingDone()
                    destinations.afterOnboarding()
                },
            )
        }

        composable<Route.NotificationRationale> {
            NotificationRationaleScreen(
                onDecision = { granted ->
                    preferences.notificationRationaleShown = true
                    scope.launch { preferences.setReminderEnabled(granted) }
                    destinations.afterNotificationChoice()
                },
            )
        }

        composable<Route.Home> {
            // Back at a tab root offers an exit rather than silently killing the app.
            var showExitDialog by rememberSaveable { mutableStateOf(false) }
            // Home's "Add Item" row opens the sheet in place. Sending the user to the My
            // Stuff tab first made them find the button again on the other screen.
            var showAddSheet by rememberSaveable { mutableStateOf(false) }

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            // PickVisualMedia, not a storage permission: the picker runs out of process and
            // hands back exactly the one image the user chose (CODE PRD §6.4).
            val pickPhoto = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val bitmap = decodePickedImage(context, uri)
                        if (bitmap != null) {
                            modesViewModel.identifyFromPhoto(uri.toString(), bitmap)
                            destinations.toBeforeYouThrowIt()
                        } else {
                            Toast.makeText(
                                context,
                                R.string.throwit_photo_unknown,
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                }
            }
            val activity = LocalActivity.current
            BackHandler { showExitDialog = true }

            if (showExitDialog) {
                UDialog(
                    title = stringResource(R.string.dialog_exit_title),
                    body = stringResource(R.string.dialog_exit_body, unfinishedCount),
                    confirmLabel = stringResource(R.string.dialog_stay),
                    onConfirm = { showExitDialog = false },
                    dismissLabel = stringResource(R.string.dialog_exit),
                    onDismiss = {
                        showExitDialog = false
                        activity?.finish()
                    },
                    icon = UwyhIcons.Door,
                )
            }

            UwyhTabScaffold(current = Route.Home, destinations = destinations) { padding ->
                HomeScreen(
                    contentPadding = padding,
                    onCombine = destinations.toCombine,
                    onSurprise = destinations.toSurprise,
                    onZeroBuy = destinations.toZeroBuy,
                    onOneObject = destinations.toOneObject,
                    onWhatIf = destinations.toWhatIf,
                    onAddItem = { showAddSheet = true },
                    onBeforeYouThrowIt = {
                        modesViewModel.clearThrowItPhoto()
                        destinations.toBeforeYouThrowIt()
                    },
                    onBrowsePhoto = {
                        pickPhoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onProject = destinations.toProject,
                    onDiscover = destinations.toDiscover,
                    onChallenges = destinations.toChallenges,
                    onImpact = destinations.toImpact,
                    onCreations = destinations.toCreations,
                )
            }

            if (showAddSheet) {
                AddItemFlow(
                    onDismiss = { showAddSheet = false },
                    viewModel = addItemViewModel,
                )
            }
        }

        composable<Route.MyStuff> {
            var showAddSheet by rememberSaveable { mutableStateOf(false) }

            UwyhTabScaffold(current = Route.MyStuff, destinations = destinations) { padding ->
                MyStuffScreen(
                    contentPadding = padding,
                    onAddItem = { showAddSheet = true },
                    onScan = destinations.toScan,
                    onCombineSelected = { ids ->
                        combineViewModel.setAll(ids)
                        destinations.toCombine()
                    },
                )
            }

            if (showAddSheet) {
                AddItemFlow(
                    onDismiss = { showAddSheet = false },
                    viewModel = addItemViewModel,
                )
            }
        }

        composable<Route.CombineSelect> {
            UwyhTabScaffold(current = Route.CombineSelect, destinations = destinations) { padding ->
                CombineSelectScreen(
                    contentPadding = padding,
                    onBack = destinations.backToHome,
                    onCombine = destinations.toCombineLoading,
                    viewModel = combineViewModel,
                )
            }
        }

        composable<Route.CombineLoading> {
            CombineLoadingScreen(onDone = destinations.loadingToResults)
        }

        composable<Route.CombineResults> {
            CombineResultsScreen(
                onBack = destinations.back,
                onProject = destinations.toProject,
                onChangeItems = destinations.back,
                onSurprise = destinations.toSurprise,
                onFixKinds = destinations.toMyStuff,
                viewModel = combineViewModel,
            )
        }

        composable<Route.Discover> {
            UwyhTabScaffold(current = Route.Discover, destinations = destinations) { padding ->
                DiscoverScreen(
                    contentPadding = padding,
                    onCollection = { destinations.toDiscoverList(it.name) },
                    onCategory = { destinations.toDiscoverList(it.name) },
                    onProject = destinations.toProject,
                )
            }
        }

        composable<Route.DiscoverList> { entry ->
            DiscoverListScreen(
                filterName = entry.toRoute<Route.DiscoverList>().filter,
                onBack = destinations.back,
                onProject = destinations.toProject,
            )
        }

        composable<Route.ProjectDetails> {
            ProjectDetailsScreen(
                onBack = destinations.back,
                onStartMaking = destinations.toGuide,
            )
        }

        composable<Route.CreationGuide> {
            CreationGuideScreen(
                onClose = destinations.back,
                onFinished = destinations.toCompletion,
            )
        }

        composable<Route.Completion> {
            val context = LocalContext.current
            val shareTemplate = stringResource(R.string.complete_share_text, "%1\$s")
            CompletionScreen(
                onSaved = destinations.toCreations,
                onShare = { title ->
                    // Plain text through the system chooser. No image, no link, no upload.
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareTemplate.format(title))
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, null)) }
                        .onFailure {
                            Toast.makeText(context, R.string.scan_no_link_app, Toast.LENGTH_LONG).show()
                        }
                },
                onHome = destinations.backToHome,
            )
        }

        composable<Route.Creations> {
            UwyhTabScaffold(current = Route.Creations, destinations = destinations) { padding ->
                CreationsScreen(
                    contentPadding = padding,
                    onBack = destinations.back,
                    onProject = destinations.toProject,
                    viewModel = libraryViewModel,
                )
            }
        }

        composable<Route.Favorites> {
            UwyhTabScaffold(current = Route.Favorites, destinations = destinations) { padding ->
                FavoritesScreen(
                    contentPadding = padding,
                    onBack = destinations.back,
                    onProject = destinations.toProject,
                    viewModel = libraryViewModel,
                )
            }
        }

        composable<Route.Challenges> {
            UwyhTabScaffold(current = Route.Challenges, destinations = destinations) { padding ->
                ChallengesScreen(
                    contentPadding = padding,
                    onBack = destinations.back,
                    onImpact = destinations.toImpact,
                    onProject = destinations.toProject,
                    onSeeAllChallenges = destinations.toDiscover,
                    onSeeAllAchievements = destinations.toProfile,
                )
            }
        }

        composable<Route.Impact> {
            UwyhTabScaffold(current = Route.Impact, destinations = destinations) { padding ->
                ImpactScreen(
                    contentPadding = padding,
                    onBack = destinations.back,
                )
            }
        }

        composable<Route.Profile> {
            UwyhTabScaffold(current = Route.Profile, destinations = destinations) { padding ->
                ProfileScreen(
                    contentPadding = padding,
                    onCreations = destinations.toCreations,
                    onFavorites = destinations.toFavorites,
                    onChallenges = destinations.toChallenges,
                    onLanguage = destinations.toLanguage,
                    onPrivacyPolicy = destinations.toPrivacyPolicy,
                    onLicenses = destinations.toLicenses,
                    onReset = destinations.afterReset,
                )
            }
        }

        composable<Route.Scan> {
            var showAddSheet by rememberSaveable { mutableStateOf(false) }

            ScanScreen(
                onBack = destinations.back,
                onReview = destinations.toScanReview,
                onAddByName = {
                    // Denied, no hardware, or the user chose to type it — either way the
                    // manual path is a full alternative, never a dead end. It opens here
                    // rather than bouncing back to My Stuff, so the user does not lose the
                    // viewfinder just to add one thing by name.
                    showAddSheet = true
                },
                viewModel = scanViewModel,
            )

            if (showAddSheet) {
                AddItemFlow(
                    onDismiss = { showAddSheet = false },
                    viewModel = addItemViewModel,
                )
            }
        }

        composable<Route.ScanReview> {
            ScanReviewScreen(
                onBack = destinations.back,
                onRescan = destinations.back,
                onCommitted = destinations.toMyStuff,
                viewModel = scanViewModel,
            )
        }

        composable<Route.Language> { entry ->
            val firstRun = entry.toRoute<Route.Language>().firstRun
            // Recomposition has to see the change the moment a row is tapped, and the
            // preference is a plain var, so the current code is held here too.
            var current by remember { mutableStateOf(preferences.selectedLanguageCode) }

            // The welcome step is a funnel screen: back would exit the app, so it owns a
            // handler that simply moves on rather than leaving.
            if (firstRun) {
                BackHandler {
                    preferences.languageChosen = true
                    destinations.afterLanguage()
                }
            }

            LanguageScreen(
                currentCode = current,
                firstRun = firstRun,
                onSelect = { language ->
                    current = language.languageAbbr
                    localeManager.updateLanguage(language.languageAbbr)
                },
                onContinue = {
                    if (firstRun) {
                        preferences.languageChosen = true
                        destinations.afterLanguage()
                    } else {
                        destinations.back()
                    }
                },
                onBack = destinations.back,
            )
        }

        composable<Route.PrivacyPolicy> {
            PrivacyPolicyScreen(onBack = destinations.back)
        }

        composable<Route.Licenses> {
            LicensesScreen(onBack = destinations.back)
        }

        composable<Route.SurpriseMe> {
            SurpriseScreen(
                onBack = destinations.back,
                onProject = destinations.toProject,
                viewModel = modesViewModel,
            )
        }

        composable<Route.ZeroBuy> {
            ZeroBuyScreen(
                onBack = destinations.back,
                onProject = destinations.toProject,
                viewModel = modesViewModel,
            )
        }

        composable<Route.WhatIf> {
            WhatIfScreen(
                onBack = destinations.back,
                onProject = destinations.toProject,
                viewModel = modesViewModel,
            )
        }

        composable<Route.OneObject> { entry ->
            val itemId = entry.toRoute<Route.OneObject>().itemId
            LaunchedEffect(itemId) { modesViewModel.setOneObject(itemId) }
            OneObjectScreen(
                onBack = destinations.back,
                onProject = destinations.toProject,
                viewModel = modesViewModel,
            )
        }

        composable<Route.BeforeYouThrowIt> {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            // The same picker Home's card uses, minus the hop — this screen is already the
            // destination, so a photo picked here only has to be identified.
            val pickPhoto = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val bitmap = decodePickedImage(context, uri)
                        if (bitmap != null) {
                            modesViewModel.identifyFromPhoto(uri.toString(), bitmap)
                        } else {
                            Toast.makeText(
                                context,
                                R.string.scan_photo_unreadable,
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                }
            }

            BeforeYouThrowItScreen(
                onBack = destinations.back,
                onProject = destinations.toProject,
                onPickPhoto = {
                    pickPhoto.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                viewModel = modesViewModel,
            )
        }
    }
}

