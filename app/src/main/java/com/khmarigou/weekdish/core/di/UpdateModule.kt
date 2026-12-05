package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.BuildConfig
import com.khmarigou.weekdish.core.update.BrowserUpdateLauncher
import com.khmarigou.weekdish.core.update.UpdateLauncher
import com.khmarigou.weekdish.data.update.DisabledUpdateRepository
import com.khmarigou.weekdish.data.update.GitHubUpdateRepository
import com.khmarigou.weekdish.domain.repository.UpdateRepository
import org.koin.dsl.module

/**
 * Update source of the build, from the `updateSource` Gradle property (BuildConfig.UPDATE_SOURCE). A store
 * version adds its own source here (repository + launcher); the screens stay as they are.
 */
val updateModule = module {
    when (BuildConfig.UPDATE_SOURCE) {
        UPDATE_SOURCE_GITHUB -> {
            single<UpdateRepository> {
                GitHubUpdateRepository(
                    httpClient = get(),
                    dataStore = get(),
                    clock = get(),
                    installedVersion = BuildConfig.VERSION_NAME
                )
            }
            single<UpdateLauncher> { BrowserUpdateLauncher() }
        }
        else -> {
            single<UpdateRepository> { DisabledUpdateRepository() }
            single<UpdateLauncher> { UpdateLauncher { _, _ -> } }
        }
    }
}

private const val UPDATE_SOURCE_GITHUB = "github"
