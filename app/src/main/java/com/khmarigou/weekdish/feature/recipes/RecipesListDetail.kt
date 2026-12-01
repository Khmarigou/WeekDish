package com.khmarigou.weekdish.feature.recipes

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent
import com.khmarigou.weekdish.core.ui.ListMotion

/**
 * Material 3 "list-detail" layout for the recipes. On wide windows the recipe opens in a pane next to
 * the grid; on narrower ones the grid is alone and a recipe opens as its own screen.
 *
 * @param selectedRecipeId recipe shown in the detail pane (two-pane mode only).
 * @param onOpenRecipe opens a recipe as its own screen (single-pane mode).
 */
@Composable
fun RecipesListDetail(
    isTwoPane: Boolean,
    selectedRecipeId: Long?,
    onSelectRecipe: (Long?) -> Unit,
    onOpenRecipe: (Long) -> Unit,
    listPane: @Composable (onRecipeClick: (Long) -> Unit) -> Unit,
    detailPane: @Composable (recipeId: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    // Back to a narrow window with a recipe open (rotation, split screen): show it full screen.
    LaunchedEffect(isTwoPane, selectedRecipeId) {
        if (!isTwoPane && selectedRecipeId != null) {
            onSelectRecipe(null)
            onOpenRecipe(selectedRecipeId)
        }
    }

    if (!isTwoPane) {
        Box(modifier = modifier.fillMaxSize()) { listPane(onOpenRecipe) }
        return
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            listPane { recipeId -> onSelectRecipe(recipeId) }
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = 8.dp, end = 16.dp, bottom = 16.dp)
                .testTag(RECIPE_DETAIL_PANE_TAG)
        ) {
            AnimatedContent(
                targetState = selectedRecipeId,
                transitionSpec = { ListMotion.sequencedFade },
                label = "recipeDetailPane"
            ) { recipeId ->
                if (recipeId == null) {
                    EmptyTabContent(
                        icon = Icons.Outlined.RestaurantMenu,
                        title = stringResource(R.string.recipes_pane_empty_title),
                        subtitle = stringResource(R.string.recipes_pane_empty_subtitle),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    detailPane(recipeId)
                }
            }
        }
    }
}

const val RECIPE_DETAIL_PANE_TAG = "recipe_detail_pane"

@Preview(showBackground = true, widthDp = 1100, heightDp = 700)
@Composable
private fun RecipesListDetailPreview() {
    WeekDishTheme {
        RecipesListDetail(
            isTwoPane = true,
            selectedRecipeId = null,
            onSelectRecipe = {},
            onOpenRecipe = {},
            listPane = { RecipesScreenContent(RecipesUiState(isLoading = true), {}, {}, it, {}) },
            detailPane = {}
        )
    }
}
