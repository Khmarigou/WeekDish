package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.data.repository.DefaultTagRepository
import com.khmarigou.weekdish.data.repository.DefaultTags
import com.khmarigou.weekdish.data.repository.ResourceDefaultTags
import com.khmarigou.weekdish.data.repository.RoomMealPlanRepository
import com.khmarigou.weekdish.data.repository.RoomPantryRepository
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.data.repository.RoomShoppingRepository
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import com.khmarigou.weekdish.domain.repository.TagRepository
import com.khmarigou.weekdish.domain.shopping.ObserveWeekShoppingListUseCase
import com.khmarigou.weekdish.domain.shopping.AddPantryItemsToShoppingUseCase
import com.khmarigou.weekdish.domain.shopping.StorePurchasesUseCase
import com.khmarigou.weekdish.feature.settings.SettingsViewModel
import com.khmarigou.weekdish.feature.tags.TagsViewModel
import com.khmarigou.weekdish.feature.shopping.ShoppingViewModel
import com.khmarigou.weekdish.domain.planner.CopyWeekUseCase
import com.khmarigou.weekdish.domain.planner.GenerateWeekPlanUseCase
import com.khmarigou.weekdish.domain.planner.MealPlanGenerator
import com.khmarigou.weekdish.domain.planner.ReplaceMealUseCase
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import com.khmarigou.weekdish.domain.repository.PantryRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.feature.pantry.PantryViewModel
import com.khmarigou.weekdish.feature.planner.PlannerViewModel
import com.khmarigou.weekdish.feature.recipes.RecipesViewModel
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import com.khmarigou.weekdish.feature.recipes.websearch.RecipeWebSearchViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.domain.donation.DonationLink
import com.khmarigou.weekdish.feature.donation.DonationReminderViewModel
import org.koin.android.ext.koin.androidContext
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.data.print.AndroidRecipePdfExporter
import com.khmarigou.weekdish.data.share.FileRecipeSharing
import com.khmarigou.weekdish.data.share.ContentResolverTextFileReader
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.TextFileReader
import java.time.Clock
import kotlin.random.Random

val appModule = module {
    includes(databaseModule, networkModule, preferencesModule, updateModule, timerModule)

    single<RecipeRepository> {
        RoomRecipeRepository(database = get(), recipeDao = get(), ingredientDao = get())
    }
    single<DefaultTags> { ResourceDefaultTags(context = androidContext()) }
    single<TagRepository> {
        DefaultTagRepository(
            database = get(),
            recipeDao = get(),
            library = get(),
            plannerPreferences = get(),
            defaultTags = get()
        )
    }
    single<PantryRepository> {
        RoomPantryRepository(database = get(), pantryDao = get(), ingredientDao = get())
    }
    single<MealPlanRepository> {
        RoomMealPlanRepository(database = get(), mealPlanDao = get(), settingsRepository = get())
    }
    single<ShoppingRepository> { RoomShoppingRepository(shoppingDao = get()) }
    single { FileRecipeImageStore(context = androidContext()) }
    single<RecipeImageStore> { get<FileRecipeImageStore>() }
    single<RecipeSharing> { FileRecipeSharing(context = androidContext(), imageFiles = get()) }
    single { IncomingRecipeContent() }
    single<TextFileReader> { ContentResolverTextFileReader(context = androidContext()) }
    single<RecipePdfExporter> { AndroidRecipePdfExporter(context = androidContext(), imageFiles = get()) }

    single<Clock> { Clock.systemDefaultZone() }
    single<Random> { Random.Default }
    singleOf(::MealPlanGenerator)
    factoryOf(::GenerateWeekPlanUseCase)
    factoryOf(::CopyWeekUseCase)
    factoryOf(::ReplaceMealUseCase)
    factoryOf(::ObserveWeekShoppingListUseCase)
    factoryOf(::StorePurchasesUseCase)
    factoryOf(::AddPantryItemsToShoppingUseCase)

    viewModelOf(::RecipesViewModel)
    viewModel {
        DonationReminderViewModel(
            repository = get(),
            clock = get(),
            donationsAvailable = DonationLink.isConfigured() ||
                androidContext().resources.getBoolean(R.bool.preview_donation_placeholder)
        )
    }
    viewModelOf(::PantryViewModel)
    viewModelOf(::PlannerViewModel)
    viewModelOf(::ShoppingViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::TagsViewModel)
    viewModel { (recipeId: Long, initialServings: Int) ->
        RecipeDetailViewModel(
            recipeId = recipeId,
            initialServings = initialServings,
            recipeRepository = get(),
            imageStore = get(),
            recipeSharing = get(),
            recipePdfExporter = get()
        )
    }
    viewModel { (query: String) ->
        RecipeWebSearchViewModel(
            query = query,
            settingsRepository = get(),
            webRecipeImporter = get(),
            pendingImportStore = get()
        )
    }
    viewModel { (recipeId: Long, fromImport: Boolean) ->
        RecipeEditViewModel(
            recipeId = recipeId,
            fromImport = fromImport,
            recipeRepository = get(),
            pendingImportStore = get(),
            imageStore = get(),
            tagRepository = get()
        )
    }
}
