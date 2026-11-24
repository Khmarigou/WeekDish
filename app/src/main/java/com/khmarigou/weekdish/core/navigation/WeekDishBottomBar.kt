package com.khmarigou.weekdish.core.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import com.khmarigou.weekdish.core.theme.WeekDishTheme

@Composable
fun WeekDishBottomBar(
    currentDestination: NavDestination?,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    WeekDishBottomBarContent(
        selectedDestination = TopLevelDestination.entries.firstOrNull { destination ->
            currentDestination?.hierarchy?.any { it.hasRoute(destination.routeClass) } == true
        } ?: TopLevelDestination.RECIPES,
        onSelectDestination = onSelectDestination,
        modifier = modifier
    )
}

@Composable
fun WeekDishBottomBarContent(
    selectedDestination: TopLevelDestination,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(modifier = modifier) {
        TopLevelDestination.entries.forEach { destination ->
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
