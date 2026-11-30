package com.khmarigou.weekdish.core.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.khmarigou.weekdish.feature.pantry.PantryScreen
import com.khmarigou.weekdish.feature.planner.PlannerScreen
import com.khmarigou.weekdish.feature.recipes.RecipesScreen
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailScreen
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditScreen
import com.khmarigou.weekdish.feature.recipes.websearch.RecipeWebSearchScreen
import com.khmarigou.weekdish.feature.settings.AboutScreen
import com.khmarigou.weekdish.feature.settings.SettingsScreen
import com.khmarigou.weekdish.feature.shopping.ShoppingScreen

@Composable
fun WeekDishApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeTopLevel = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (activeTopLevel != null) {
                WeekDishBottomBar(
                    currentDestination = currentDestination,
                    onSelectDestination = { destination ->
                        navController.navigateToTopLevel(destination)
                    }
                )
            }
        }
    ) { innerPadding ->
        WeekDishNavHost(
            navController = navController,
            modifier = if (activeTopLevel != null) {
                Modifier.padding(innerPadding)
            } else {
                Modifier
            }
        )
    }
}

@Composable
fun WeekDishNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = RecipesRoute,
        modifier = modifier
    ) {
        composable<RecipesRoute> {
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
        composable<RecipeDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RecipeDetailRoute>()
            RecipeDetailScreen(
                recipeId = route.recipeId,
                initialServings = route.servings,
                onBackClick = { navController.popBackStack() },
                onEditClick = { recipeId ->
                    navController.navigate(RecipeEditRoute(recipeId))
                }
            )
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
            PlannerScreen(
                onOpenRecipe = { recipeId, servings ->
                    navController.navigate(RecipeDetailRoute(recipeId, servings))
                }
            )
        }
        composable<ShoppingRoute> {
            ShoppingScreen()
        }
        composable<PantryRoute> {
            PantryScreen()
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
