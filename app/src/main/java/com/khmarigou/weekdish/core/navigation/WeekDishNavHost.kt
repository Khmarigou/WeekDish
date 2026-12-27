package com.khmarigou.weekdish.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.khmarigou.weekdish.core.navigation.NavTransitions.enter
import com.khmarigou.weekdish.core.navigation.NavTransitions.exit
import com.khmarigou.weekdish.core.navigation.NavTransitions.popEnter
import com.khmarigou.weekdish.core.navigation.NavTransitions.popExit
import com.khmarigou.weekdish.core.ui.LocalNavAnimatedVisibilityScope
import com.khmarigou.weekdish.core.theme.ProvideBackgroundContentColor
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.LocalSharedTransitionScope
import com.khmarigou.weekdish.core.ui.isExpandedWindow
import com.khmarigou.weekdish.core.ui.isWideWindow
import com.khmarigou.weekdish.feature.recipes.RecipesListDetail
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.UpdateRepository
import com.khmarigou.weekdish.domain.update.UpdateState
import org.koin.compose.koinInject
import org.koin.androidx.compose.koinViewModel
import com.khmarigou.weekdish.feature.donation.DonationReminderSheet
import com.khmarigou.weekdish.feature.donation.DonationReminderViewModel
import com.khmarigou.weekdish.feature.pantry.PantryScreen
import com.khmarigou.weekdish.feature.planner.PlannerScreen
import com.khmarigou.weekdish.data.timer.CookingStepLink
import com.khmarigou.weekdish.feature.recipes.RecipesScreen
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailScreen
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditScreen
import com.khmarigou.weekdish.feature.recipes.websearch.RecipeWebSearchScreen
import com.khmarigou.weekdish.feature.settings.AboutScreen
import com.khmarigou.weekdish.feature.settings.WhatsNewScreen
import com.khmarigou.weekdish.feature.tags.TagsScreen
import com.khmarigou.weekdish.feature.settings.SettingsScreen
import com.khmarigou.weekdish.feature.shopping.ShoppingScreen

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun WeekDishApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    /** Tablets and other wide windows get a navigation rail on the left instead of the bottom bar. */
    useNavigationRail: Boolean = isWideWindow(),
    cookingStepToOpen: CookingStepLink? = null,
    onCookingStepOpened: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // A recipe file or text received from another app is imported by the recipe list: bring it to the front.
    val incomingRecipeContent = koinInject<IncomingRecipeContent>()
    val incomingContent by incomingRecipeContent.pending.collectAsStateWithLifecycle()
    LaunchedEffect(incomingContent) {
        if (incomingContent != null) navController.popBackStack(RecipesRoute, inclusive = false)
    }
    LaunchedEffect(cookingStepToOpen) {
        val recipeId = cookingStepToOpen?.recipeId ?: return@LaunchedEffect
        // Already on the recipe: it stays as it is, with the servings chosen for it.
        val current = navController.currentBackStackEntry
            ?.takeIf { it.destination.hasRoute(RecipeDetailRoute::class) }
            ?.toRoute<RecipeDetailRoute>()
        if (current?.recipeId != recipeId) navController.navigate(RecipeDetailRoute(recipeId))
    }
    val activeTopLevel = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
    }

    // Null until the settings are read, so a hidden tab never flashes in the bar at launch.
    val settingsRepository = koinInject<AppSettingsRepository>()
    val settings by remember(settingsRepository) { settingsRepository.observeSettings() }
        .collectAsStateWithLifecycle(initialValue = null)
    val visibleTabs = settings?.let { TopLevelDestination.visible(it.hiddenTabs) }
    // A single tab needs no navigation at all: the recipes screen then takes the whole height.
    val hasNavigation = visibleTabs != null && visibleTabs.size > 1
    LaunchedEffect(activeTopLevel, visibleTabs) {
        if (activeTopLevel != null && visibleTabs != null && activeTopLevel !in visibleTabs) {
            navController.navigateToTopLevel(TopLevelDestination.RECIPES)
        }
    }

    // Rare donation reminder, only on the recipe list so it never interrupts a task.
    val donationReminder = koinViewModel<DonationReminderViewModel>()
    val showDonationReminder by donationReminder.showReminder.collectAsStateWithLifecycle()
    if (showDonationReminder && activeTopLevel == TopLevelDestination.RECIPES) {
        DonationReminderSheet(
            onDonate = donationReminder::onDonate,
            onLater = donationReminder::onLater,
            onNeverAgain = donationReminder::onNeverAgain
        )
    }

    // The bar height is remembered while the bar is hidden: tab screens keep the same bottom padding
    // during a transition instead of jumping when the bar leaves (it used to shift the whole screen).
    val density = LocalDensity.current
    var bottomBarHeight by remember { mutableStateOf(0.dp) }
    var railWidth by remember { mutableStateOf(0.dp) }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topLevelPadding = when {
        !hasNavigation -> PaddingValues(top = statusBarTop, bottom = navigationBarBottom)
        useNavigationRail -> PaddingValues(start = railWidth, top = statusBarTop, bottom = navigationBarBottom)
        else -> PaddingValues(top = statusBarTop, bottom = bottomBarHeight)
    }

    ProvideBackgroundContentColor {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    WeekDishNavHost(
                        navController = navController,
                        topLevelPadding = topLevelPadding,
                        modifier = Modifier.fillMaxSize(),
                        cookingStepToOpen = cookingStepToOpen,
                        onCookingStepOpened = onCookingStepOpened
                    )
                }
            }

            if (useNavigationRail) {
                // Like the bottom bar, the rail leaves to the side on detail screens and its width
                // stays reserved meanwhile, so tab screens do not jump.
                AnimatedVisibility(
                    visible = activeTopLevel != null && hasNavigation,
                    enter = slideInHorizontally { -it },
                    exit = slideOutHorizontally { -it },
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    WeekDishNavigationRail(
                        currentDestination = currentDestination,
                        destinations = visibleTabs.orEmpty(),
                        onSelectDestination = { destination ->
                            navController.navigateToTopLevel(destination)
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .onSizeChanged { size -> railWidth = with(density) { size.width.toDp() } }
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = activeTopLevel != null && hasNavigation,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    WeekDishBottomBar(
                        currentDestination = currentDestination,
                        destinations = visibleTabs.orEmpty(),
                        onSelectDestination = { destination ->
                            navController.navigateToTopLevel(destination)
                        },
                        modifier = Modifier.onSizeChanged { size ->
                            bottomBarHeight = with(density) { size.height.toDp() }
                        }
                    )
                }
            }
        }
    }
}

/** Wraps a tab screen with the fixed status bar and navigation bar padding. */
@Composable
private fun TopLevelScreen(
    padding: PaddingValues,
    maxContentWidth: Dp = Dp.Unspecified,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            // The padding already covers the system bars: screens inside must not add them again.
            .consumeWindowInsets(padding),
        contentAlignment = Alignment.TopCenter
    ) {
        // On wide screens lists stay at a readable width instead of stretching.
        Box(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxSize()) {
            content()
        }
    }
}

/** Gives the screen access to its navigation animation, needed by shared element transitions. */
@Composable
private fun AnimatedVisibilityScope.SharedElementsHost(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this, content = content)
}

@Composable
fun WeekDishNavHost(
    navController: NavHostController,
    topLevelPadding: PaddingValues,
    modifier: Modifier = Modifier,
    cookingStepToOpen: CookingStepLink? = null,
    onCookingStepOpened: () -> Unit = {}
) {
    // Badge on the settings button of the recipe list while a new version has not been looked at.
    val updateRepository = koinInject<UpdateRepository>()
    val updateState by remember(updateRepository) { updateRepository.observeState() }
        .collectAsStateWithLifecycle(initialValue = UpdateState.None)
    val showSettingsBadge = (updateState as? UpdateState.Available)?.seen == false

    NavHost(
        navController = navController,
        startDestination = RecipesRoute,
        modifier = modifier,
        enterTransition = { enter() },
        exitTransition = { exit() },
        popEnterTransition = { popEnter() },
        popExitTransition = { popExit() },
        // Without these, the back gesture (predictive back) uses the library's scale-out instead.
        predictivePopEnterTransition = { popEnter() },
        predictivePopExitTransition = { popExit() }
    ) {
        composable<RecipesRoute> {
            val isTwoPane = isExpandedWindow()
            var selectedRecipeId by rememberSaveable { mutableStateOf<Long?>(null) }
            SharedElementsHost {
                // Side by side there is no screen change, so no card-to-detail image transition.
                val visibilityScope = if (isTwoPane) null else LocalNavAnimatedVisibilityScope.current
                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides visibilityScope) {
                    TopLevelScreen(topLevelPadding) {
                        RecipesListDetail(
                            isTwoPane = isTwoPane,
                            selectedRecipeId = selectedRecipeId,
                            onSelectRecipe = { selectedRecipeId = it },
                            onOpenRecipe = { recipeId -> navController.navigate(RecipeDetailRoute(recipeId)) },
                            listPane = { onRecipeClick ->
                                RecipesScreen(
                                    onRecipeClick = onRecipeClick,
                                    onAddRecipeClick = {
                                        navController.navigate(RecipeEditRoute())
                                    },
                                    onImportedPreviewClick = {
                                        navController.navigate(RecipeEditRoute(fromImport = true))
                                    },
                                    onSettingsClick = { navController.navigate(SettingsRoute) },
                                    onWebSearch = { query -> navController.navigate(RecipeWebSearchRoute(query)) },
                                    selectedRecipeId = selectedRecipeId.takeIf { isTwoPane },
                                    showSettingsBadge = showSettingsBadge,
                                    onRecipesDeleted = { ids ->
                                        if (selectedRecipeId in ids) selectedRecipeId = null
                                    }
                                )
                            },
                            detailPane = { recipeId ->
                                RecipeDetailScreen(
                                    recipeId = recipeId,
                                    // Called once the recipe is deleted: the pane goes back to its placeholder.
                                    onBackClick = { selectedRecipeId = null },
                                    onEditClick = { id -> navController.navigate(RecipeEditRoute(id)) },
                                    inPane = true
                                )
                            }
                        )
                    }
                }
            }
        }
        composable<RecipeDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RecipeDetailRoute>()
            SharedElementsHost {
                RecipeDetailScreen(
                    recipeId = route.recipeId,
                    initialServings = route.servings,
                    stepToOpen = cookingStepToOpen?.takeIf { it.recipeId == route.recipeId }?.stepIndex,
                    onStepOpened = onCookingStepOpened,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { recipeId ->
                        navController.navigate(RecipeEditRoute(recipeId))
                    }
                )
            }
        }
        composable<RecipeEditRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RecipeEditRoute>()
            RecipeEditScreen(
                recipeId = route.recipeId,
                fromImport = route.fromImport,
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
                onManageTagsClick = { navController.navigate(TagsRoute) }
            )
        }
        composable<PlannerRoute> {
            // No width cap: on a wide tablet the whole week is laid out in seven columns.
            TopLevelScreen(topLevelPadding) {
                PlannerScreen(
                    onOpenRecipe = { recipeId, servings ->
                        navController.navigate(RecipeDetailRoute(recipeId, servings))
                    }
                )
            }
        }
        composable<ShoppingRoute> {
            TopLevelScreen(topLevelPadding, maxContentWidth = ContentWidth.List) { ShoppingScreen() }
        }
        composable<PantryRoute> {
            // Two panes on wide screens use the whole width; otherwise the list keeps a readable width.
            val pantryWidth = if (isExpandedWindow()) Dp.Unspecified else ContentWidth.List
            TopLevelScreen(topLevelPadding, maxContentWidth = pantryWidth) { PantryScreen() }
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onAboutClick = { navController.navigate(AboutRoute) },
                onWhatsNewClick = { navController.navigate(WhatsNewRoute) },
                onTagsClick = { navController.navigate(TagsRoute) }
            )
        }
        composable<TagsRoute> {
            TagsScreen(onBackClick = { navController.popBackStack() })
        }
        composable<RecipeWebSearchRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RecipeWebSearchRoute>()
            RecipeWebSearchScreen(
                query = route.query,
                onClose = { navController.popBackStack() },
                onImportedPreview = {
                    navController.navigate(RecipeEditRoute(fromImport = true)) {
                        popUpTo<RecipeWebSearchRoute> { inclusive = true }
                    }
                }
            )
        }
        composable<AboutRoute> {
            AboutScreen(onBackClick = { navController.popBackStack() })
        }
        composable<WhatsNewRoute> {
            WhatsNewScreen(onBackClick = { navController.popBackStack() })
        }
    }
}

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    val startDestinationId = graph.findStartDestination().id
    val navOptions: NavOptionsBuilder.() -> Unit = {
        popUpTo(startDestinationId) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
    when (destination) {
        TopLevelDestination.RECIPES -> navigate(RecipesRoute, navOptions)
        TopLevelDestination.PLANNER -> navigate(PlannerRoute, navOptions)
        TopLevelDestination.SHOPPING -> navigate(ShoppingRoute, navOptions)
        TopLevelDestination.PANTRY -> navigate(PantryRoute, navOptions)
    }
}
