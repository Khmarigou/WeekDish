package com.khmarigou.weekdish.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.khmarigou.weekdish.core.ui.LocalSharedTransitionScope
import com.khmarigou.weekdish.data.share.IncomingRecipeFiles
import org.koin.compose.koinInject
import com.khmarigou.weekdish.feature.pantry.PantryScreen
import com.khmarigou.weekdish.feature.planner.PlannerScreen
import com.khmarigou.weekdish.feature.recipes.RecipesScreen
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailScreen
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditScreen
import com.khmarigou.weekdish.feature.recipes.websearch.RecipeWebSearchScreen
import com.khmarigou.weekdish.feature.settings.AboutScreen
import com.khmarigou.weekdish.feature.settings.SettingsScreen
import com.khmarigou.weekdish.feature.shopping.ShoppingScreen

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun WeekDishApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // A recipe file opened from another app is imported by the recipe list: bring it to the front.
    val incomingRecipeFiles = koinInject<IncomingRecipeFiles>()
    val incomingFile by incomingRecipeFiles.pending.collectAsStateWithLifecycle()
    LaunchedEffect(incomingFile) {
        if (incomingFile != null) navController.popBackStack(RecipesRoute, inclusive = false)
    }
    val activeTopLevel = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
    }

    // The bar height is remembered while the bar is hidden: tab screens keep the same bottom padding
    // during a transition instead of jumping when the bar leaves (it used to shift the whole screen).
    val density = LocalDensity.current
    var bottomBarHeight by remember { mutableStateOf(0.dp) }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topLevelPadding = PaddingValues(top = statusBarTop, bottom = bottomBarHeight)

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
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            AnimatedVisibility(
                visible = activeTopLevel != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                WeekDishBottomBar(
                    currentDestination = currentDestination,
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

/** Wraps a tab screen with the fixed status bar and navigation bar padding. */
@Composable
private fun TopLevelScreen(padding: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
    ) {
        content()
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
    modifier: Modifier = Modifier
) {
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
            SharedElementsHost {
                TopLevelScreen(topLevelPadding) {
                    RecipesScreen(
                        onRecipeClick = { recipeId ->
                            navController.navigate(RecipeDetailRoute(recipeId))
                        },
                        onAddRecipeClick = {
                            navController.navigate(RecipeEditRoute())
                        },
                        onImportedPreviewClick = {
                            navController.navigate(RecipeEditRoute(fromImport = true))
                        },
                        onSettingsClick = { navController.navigate(SettingsRoute) },
                        onWebSearch = { query -> navController.navigate(RecipeWebSearchRoute(query)) }
                    )
                }
            }
        }
        composable<RecipeDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RecipeDetailRoute>()
            SharedElementsHost {
                RecipeDetailScreen(
                    recipeId = route.recipeId,
                    initialServings = route.servings,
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
                onSaved = { navController.popBackStack() }
            )
        }
        composable<PlannerRoute> {
            TopLevelScreen(topLevelPadding) {
                PlannerScreen(
                    onOpenRecipe = { recipeId, servings ->
                        navController.navigate(RecipeDetailRoute(recipeId, servings))
                    }
                )
            }
        }
        composable<ShoppingRoute> {
            TopLevelScreen(topLevelPadding) { ShoppingScreen() }
        }
        composable<PantryRoute> {
            TopLevelScreen(topLevelPadding) { PantryScreen() }
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onAboutClick = { navController.navigate(AboutRoute) }
            )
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
