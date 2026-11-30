package com.khmarigou.weekdish.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStorePlannerPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) : PlannerPreferencesRepository {

    override fun observeExcludedTags(): Flow<Set<String>> =
        dataStore.data.map { preferences -> preferences[EXCLUDED_TAGS].orEmpty() }

    override suspend fun setExcludedTags(tags: Set<String>) {
        dataStore.edit { preferences -> preferences[EXCLUDED_TAGS] = tags }
    }

    private companion object {
        val EXCLUDED_TAGS = stringSetPreferencesKey("planner_excluded_tags")
    }
}
