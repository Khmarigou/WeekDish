package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.data.remote.FacebookPostExtractor
import com.khmarigou.weekdish.data.remote.InstagramCaptionReader
import com.khmarigou.weekdish.data.remote.OkHttpWebRecipeImporter
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.remote.RecipeHtmlExtractor
import com.khmarigou.weekdish.data.remote.VideoPageExtractor
import com.khmarigou.weekdish.data.remote.WebViewInstagramCaptionReader
import com.khmarigou.weekdish.domain.recipeimport.RecipeTextReader
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val networkModule = module {
    single {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
    single { RecipeHtmlExtractor() }
    single { VideoPageExtractor() }
    single { FacebookPostExtractor() }
    single { RecipeTextReader(recipeRepository = get(), settingsRepository = get()) }
    single<InstagramCaptionReader> { WebViewInstagramCaptionReader(androidContext()) }
    single { PendingRecipeImportStore() }
    single<WebRecipeImporter> {
        OkHttpWebRecipeImporter(
            httpClient = get(),
            htmlExtractor = get(),
            videoExtractor = get(),
            facebookExtractor = get(),
            textReader = get(),
            instagramCaptionReader = get()
        )
    }
}
