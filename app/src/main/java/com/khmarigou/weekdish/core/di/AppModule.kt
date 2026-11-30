package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.data.repository.RoomPantryRepository
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.domain.repository.PantryRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.feature.pantry.PantryViewModel
import com.khmarigou.weekdish.feature.recipes.RecipesViewModel
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    includes(databaseModule, networkModule)

    single<RecipeRepository> {
        RoomRecipeRepository(database = get(), recipeDao = get(), ingredientDao = get())
    }
    single<PantryRepository> {
        RoomPantryRepository(database = get(), pantryDao = get(), ingredientDao = get())
    }

    viewModelOf(::RecipesViewModel)
    viewModelOf(::PantryViewModel)
    viewModel { (recipeId: Long) ->
        RecipeDetailViewModel(
            recipeId = recipeId,
            recipeRepository = get()
        )
    }
    viewModel { (recipeId: Long, fromImport: Boolean) ->
        RecipeEditViewModel(
            recipeId = recipeId,
            fromImport = fromImport,
            recipeRepository = get(),
            pendingImportStore = get()
        )
    }
}
