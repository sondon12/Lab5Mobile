package com.example.airportsapp.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {

    companion object {
        private val KEY_LAST_SEARCH_QUERY = stringPreferencesKey("last_search_query")
    }

    val lastSearchQuery: Flow<String>
        get() = context.dataStore.data.map { preferences ->
            preferences[KEY_LAST_SEARCH_QUERY] ?: ""
        }

    suspend fun saveLastSearchQuery(query: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_SEARCH_QUERY] = query
        }
    }
}