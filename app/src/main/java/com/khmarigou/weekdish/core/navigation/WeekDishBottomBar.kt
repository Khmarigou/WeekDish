package com.khmarigou.weekdish.core.navigation

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.model.OptionalTab

@Composable
fun WeekDishBottomBar(
    currentDestination: NavDestination?,
    destinations: List<TopLevelDestination>,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    WeekDishBottomBarContent(
        selectedDestination = TopLevelDestination.entries.firstOrNull { destination ->
            currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
        } ?: TopLevelDestination.RECIPES,
        destinations = destinations,
        onSelectDestination = onSelectDestination,
        modifier = modifier
    )
}

@Composable
fun WeekDishBottomBarContent(
    selectedDestination: TopLevelDestination,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<TopLevelDestination> = TopLevelDestination.entries
) {
    NavigationBar(modifier = modifier.testTag(NAVIGATION_BAR_TAG)) {
        destinations.forEach { destination ->
            val selected = destination == selectedDestination
            val label = stringResource(destination.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = label
                    )
                },
                label = { Text(text = label) }
            )
        }
    }
}

/** Vertical navigation for wide windows (tablets): same tabs as the bottom bar, on the left. */
@Composable
fun WeekDishNavigationRail(
    currentDestination: NavDestination?,
    destinations: List<TopLevelDestination>,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    WeekDishNavigationRailContent(
        selectedDestination = TopLevelDestination.entries.firstOrNull { destination ->
            currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
        } ?: TopLevelDestination.RECIPES,
        destinations = destinations,
        onSelectDestination = onSelectDestination,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WeekDishNavigationRailContent(
    selectedDestination: TopLevelDestination,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<TopLevelDestination> = TopLevelDestination.entries
) {
    WideNavigationRail(modifier = modifier.testTag(NAVIGATION_RAIL_TAG)) {
        destinations.forEach { destination ->
            val selected = destination == selectedDestination
            val label = stringResource(destination.labelRes)
            WideNavigationRailItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = label
                    )
                },
                label = { Text(text = label) },
                railExpanded = false
            )
        }
    }
}

const val NAVIGATION_RAIL_TAG = "navigation_rail"
const val NAVIGATION_BAR_TAG = "navigation_bar"

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun WeekDishNavigationRailPreview() {
    WeekDishTheme {
        WeekDishNavigationRailContent(
            selectedDestination = TopLevelDestination.PLANNER,
            onSelectDestination = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WeekDishBottomBarPreview() {
    WeekDishTheme {
        WeekDishBottomBarContent(
            selectedDestination = TopLevelDestination.RECIPES,
            onSelectDestination = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WeekDishBottomBarWithoutPantryPreview() {
    WeekDishTheme {
        WeekDishBottomBarContent(
            selectedDestination = TopLevelDestination.SHOPPING,
            onSelectDestination = {},
            destinations = TopLevelDestination.visible(setOf(OptionalTab.PANTRY))
        )
    }
}
