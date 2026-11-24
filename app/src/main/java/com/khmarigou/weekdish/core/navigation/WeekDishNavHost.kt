package com.khmarigou.weekdish.core.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.khmarigou.weekdish.feature.pantry.PantryScreen
import com.khmarigou.weekdish.feature.planner.PlannerScreen
import com.khmarigou.weekdish.feature.recipes.RecipesScreen
import com.khmarigou.weekdish.feature.shopping.ShoppingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekDishApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeTab = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
    } ?: TopLevelDestination.RECIPES

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(activeTab.labelRes)) }
            )
        },
        bottomBar = {
            WeekDishBottomBar(
                currentDestination = currentDestination,
                onSelectDestination = { destination ->
                    navController.navigateToTopLevel(destination)
                }
            )
        }
    ) { innerPadding ->
        WeekDishNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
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
            RecipesScreen()
        }
        composable<PlannerRoute> {
            PlannerScreen()
        }
        composable<ShoppingRoute> {
            ShoppingScreen()
        }
        composable<PantryRoute> {
            PantryScreen()
        }
    }
}

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    val startDestinationId = graph.findStartDestination().id
    val navOptions: androidx.navigation.NavOptionsBuilder.() -> Unit = {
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
