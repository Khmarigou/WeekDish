package com.khmarigou.weekdish.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Tags kept by the user. Null means never edited (the defaults apply); empty means they were all removed. */
class DataStoreTagLibrary(private val dataStore: DataStore<Preferences>) {

    fun observe(): Flow<List<String>?> = dataStore.data
        .map { preferences -> preferences[TAG_LIBRARY]?.split(SEPARATOR)?.filter { it.isNotBlank() } }
        .distinctUntilChanged()

    suspend fun set(tags: List<String>?) {
        dataStore.edit { preferences ->
            if (tags == null) preferences.remove(TAG_LIBRARY) else preferences[TAG_LIBRARY] = tags.joinToString(SEPARATOR)
        }
    }

    private companion object {
        const val SEPARATOR = "\n"
        val TAG_LIBRARY = stringPreferencesKey("recipe_tag_library")
    }
}
