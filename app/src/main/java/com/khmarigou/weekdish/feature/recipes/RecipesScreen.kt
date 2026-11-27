package com.khmarigou.weekdish.feature.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent
import com.khmarigou.weekdish.core.ui.RecipeVisualBackground
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.recipeTitleScrimBrush
import com.khmarigou.weekdish.domain.model.Recipe
import org.koin.androidx.compose.koinViewModel

@Composable
fun RecipesScreen(
    onRecipeClick: (Long) -> Unit,
    onAddRecipeClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RecipesScreenContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onTagSelected = viewModel::onTagSelected,
        onRecipeClick = onRecipeClick,
        onAddRecipeClick = onAddRecipeClick,
        modifier = modifier
    )
}

@Composable
fun RecipesScreenContent(
    uiState: RecipesUiState,
    onSearchQueryChange: (String) -> Unit,
    onTagSelected: (String?) -> Unit,
    onRecipeClick: (Long) -> Unit,
    onAddRecipeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (uiState.hasAnyRecipes || uiState.searchQuery.isNotEmpty() || uiState.selectedTag != null) {
                SoftTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = stringResource(R.string.recipes_search_placeholder),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = stringResource(R.string.recipes_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )

                if (uiState.availableTags.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.selectedTag == null,
                                onClick = { onTagSelected(null) },
                                label = { Text(stringResource(R.string.recipes_filter_all)) },
                                shape = CircleShape
                            )
                        }
                        items(uiState.availableTags, key = { it }) { tag ->
                            FilterChip(
                                selected = uiState.selectedTag.equals(tag, ignoreCase = true),
                                onClick = { onTagSelected(tag) },
                                label = { Text(tag) },
                                shape = CircleShape
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            if (uiState.recipes.isEmpty()) {
                val isFiltered = uiState.hasAnyRecipes
                EmptyTabContent(
                    icon = Icons.Outlined.RestaurantMenu,
                    title = stringResource(
                        if (isFiltered) R.string.recipes_empty_filtered_title
                        else R.string.recipes_empty_title
                    ),
                    subtitle = stringResource(
                        if (isFiltered) R.string.recipes_empty_filtered_subtitle
                        else R.string.recipes_empty_subtitle
                    ),
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.recipes, key = { it.id }) { recipe ->
                        RecipeGridCard(
                            recipe = recipe,
                            onClick = { onRecipeClick(recipe.id) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddRecipeClick,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.recipes_add_cd)
            )
        }
    }
}

@Composable
private fun RecipeGridCard(
    recipe: Recipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        RecipeVisualBackground(seed = recipe.id)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.BottomCenter)
                .background(recipeTitleScrimBrush())
        )

        Text(
            text = recipe.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenEmptyPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenGridPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(
                hasAnyRecipes = true,
                availableTags = listOf("Rapide", "Végétarien"),
                recipes = listOf(
                    Recipe(id = 1L, title = "Pâtes aux légumes grillés"),
                    Recipe(id = 2L, title = "Quiche lorraine maison"),
                    Recipe(id = 3L, title = "Velouté de potimarron")
                )
            ),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}
