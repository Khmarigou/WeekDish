package com.khmarigou.weekdish.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class RecipesViewModel(
    recipeRepository: RecipeRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedTag = MutableStateFlow<String?>(null)

    val uiState: StateFlow<RecipesUiState> = combine(
        recipeRepository.observeRecipes(),
        recipeRepository.observeAllTags(),
        searchQuery,
        selectedTag
    ) { allRecipes, tags, query, activeTag ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = allRecipes.filter { recipe ->
            val matchesTag = activeTag == null || recipe.tags.any {
                it.equals(activeTag, ignoreCase = true)
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                recipe.title.lowercase().contains(normalizedQuery) ||
                recipe.ingredients.any {
                    it.ingredient.name.lowercase().contains(normalizedQuery)
                }
            matchesTag && matchesQuery
        }

        RecipesUiState(
            recipes = filtered,
            availableTags = tags,
            searchQuery = query,
            selectedTag = activeTag,
            hasAnyRecipes = allRecipes.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onTagSelected(tag: String?) {
        selectedTag.value = if (selectedTag.value.equals(tag, ignoreCase = true)) null else tag
    }
}
