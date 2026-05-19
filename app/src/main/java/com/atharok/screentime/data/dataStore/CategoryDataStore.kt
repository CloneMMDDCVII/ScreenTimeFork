package com.atharok.screentime.data.dataStore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.atharok.screentime.common.extensions.categoryDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

class CategoryDataStore(private val context: Context) {

    private val appCategoriesKey = stringPreferencesKey("app_categories_key")
    private val customCategoriesKey = stringPreferencesKey("custom_categories_key")

    private fun Flow<Preferences>.catchException(): Flow<Preferences> = catch {
        if (it is IOException) { it.printStackTrace(); emit(emptyPreferences()) } else throw it
    }

    val categoryByPackageFlow: Flow<Map<String, String>> = context.categoryDataStore.data
        .catchException()
        .map { prefs ->
            val json = prefs[appCategoriesKey] ?: return@map emptyMap()
            try { Json.decodeFromString<Map<String, String>>(json) } catch (_: Exception) { emptyMap() }
        }

    suspend fun saveCategoryForPackage(packageName: String, category: String) {
        context.categoryDataStore.edit { prefs ->
            val current: Map<String, String> = try {
                prefs[appCategoriesKey]?.let { Json.decodeFromString(it) } ?: emptyMap()
            } catch (_: Exception) { emptyMap() }
            prefs[appCategoriesKey] = Json.encodeToString(current + (packageName to category))
        }
    }

    val customCategoriesFlow: Flow<List<String>> = context.categoryDataStore.data
        .catchException()
        .map { prefs ->
            val json = prefs[customCategoriesKey] ?: return@map emptyList()
            try { Json.decodeFromString<List<String>>(json) } catch (_: Exception) { emptyList() }
        }

    suspend fun addCustomCategory(name: String) {
        context.categoryDataStore.edit { prefs ->
            val current: List<String> = try {
                prefs[customCategoriesKey]?.let { Json.decodeFromString(it) } ?: emptyList()
            } catch (_: Exception) { emptyList() }
            if (name !in current) {
                prefs[customCategoriesKey] = Json.encodeToString(current + name)
            }
        }
    }
}
