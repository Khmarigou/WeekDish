package com.khmarigou.weekdish.feature.recipes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent

@Composable
fun RecipesScreen(modifier: Modifier = Modifier) {
    RecipesScreenContent(modifier = modifier)
}

@Composable
fun RecipesScreenContent(modifier: Modifier = Modifier) {
    EmptyTabContent(
        icon = Icons.Outlined.RestaurantMenu,
        title = stringResource(R.string.recipes_empty_title),
        subtitle = stringResource(R.string.recipes_empty_subtitle),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenPreview() {
    WeekDishTheme {
        RecipesScreenContent()
    }
}
