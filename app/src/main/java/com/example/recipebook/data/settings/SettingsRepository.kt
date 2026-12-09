// DataStore: Не менее 2 сохраняемых настроек. DataStore — для пищевых предпочтений.

package com.example.recipebook.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.recipebook.data.model.AppSettings
import com.example.recipebook.data.model.RefreshResult
import com.example.recipebook.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val EXCLUDED_CATEGORIES = stringSetPreferencesKey("excluded_categories")
private val EXCLUDED_INGREDIENTS = stringSetPreferencesKey("excluded_ingredients")
private val THEME_MODE = stringPreferencesKey("theme_mode")
private val MATTE_GLASS = booleanPreferencesKey("matte_glass")
private val WIFI_ONLY = booleanPreferencesKey("wifi_only")
private val REFRESH_MINUTES = intPreferencesKey("refresh_minutes")
private val LAST_REFRESH_AT = longPreferencesKey("last_refresh_at")
private val LAST_CHECKED = intPreferencesKey("last_refresh_checked")
private val LAST_CHANGED = intPreferencesKey("last_refresh_changed")

class SettingsRepository(private val store: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                excludedCategories = prefs[EXCLUDED_CATEGORIES] ?: emptySet(),
                excludedIngredients = prefs[EXCLUDED_INGREDIENTS] ?: emptySet(),
                themeMode = prefs[THEME_MODE]
                    ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: ThemeMode.SYSTEM,
                matteGlass = prefs[MATTE_GLASS] ?: false,
                wifiOnly = prefs[WIFI_ONLY] ?: false,
                refreshMinutes = prefs[REFRESH_MINUTES] ?: 1440,
                lastRefreshAt = prefs[LAST_REFRESH_AT] ?: 0L,
                lastRefreshChecked = prefs[LAST_CHECKED] ?: 0,
                lastRefreshChanged = prefs[LAST_CHANGED] ?: 0
            )
        }

    suspend fun toggleCategory(name: String) {
        store.edit { prefs ->
            val now = prefs[EXCLUDED_CATEGORIES] ?: emptySet()
            prefs[EXCLUDED_CATEGORIES] = if (name in now) now - name else now + name
        }
    }

    suspend fun addIngredient(text: String) {
        val word = text.trim().lowercase()
        if (word.isEmpty()) return
        store.edit { prefs ->
            prefs[EXCLUDED_INGREDIENTS] = (prefs[EXCLUDED_INGREDIENTS] ?: emptySet()) + word
        }
    }

    suspend fun removeIngredient(word: String) {
        store.edit { prefs ->
            prefs[EXCLUDED_INGREDIENTS] = (prefs[EXCLUDED_INGREDIENTS] ?: emptySet()) - word
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        store.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setMatteGlass(value: Boolean) {
        store.edit { it[MATTE_GLASS] = value }
    }

    suspend fun setWifiOnly(value: Boolean) {
        store.edit { it[WIFI_ONLY] = value }
    }

    suspend fun setRefreshMinutes(value: Int) {
        store.edit { it[REFRESH_MINUTES] = value }
    }

    suspend fun saveRefresh(result: RefreshResult, at: Long) {
        store.edit {
            it[LAST_REFRESH_AT] = at
            it[LAST_CHECKED] = result.checked
            it[LAST_CHANGED] = result.changed
        }
    }
}
