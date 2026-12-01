package com.khmarigou.weekdish.di

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import com.khmarigou.weekdish.core.di.appModule
import com.khmarigou.weekdish.feature.pantry.PantryViewModel
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import com.khmarigou.weekdish.feature.recipes.websearch.RecipeWebSearchViewModel
import org.junit.Test
import com.khmarigou.weekdish.feature.donation.DonationReminderViewModel
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.definition
import org.koin.test.verify.verify

@OptIn(KoinExperimentalAPI::class)
class KoinModulesTest {
    @Test
    fun checkAllKoinModules() {
        appModule.verify(
            extraTypes = listOf(
                Context::class,
                Application::class,
                ContentResolver::class
            ),
            injections = listOf(
                definition<RecipeDetailViewModel>(Long::class, Int::class),
                definition<RecipeEditViewModel>(Long::class, Boolean::class),
                definition<PantryViewModel>(),
                definition<RecipeWebSearchViewModel>(String::class),
                // Computed in the definition from the donation link and a build resource.
                definition<DonationReminderViewModel>(Boolean::class)
            )
        )
    }
}
