// DataStore: Не менее 2 сохраняемых настроек. DataStore — для пищевых предпочтений и оформления.
// WorkManager: Не менее 1 фоновой задачи (обновление сохранённых рецептов).

package com.example.recipebook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.WorkInfo
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.model.AppSettings
import com.example.recipebook.data.model.CacheInfo
import com.example.recipebook.data.model.ThemeMode
import com.example.recipebook.data.settings.SettingsRepository
import com.example.recipebook.work.RefreshScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val store: SettingsRepository,
    private val scheduler: RefreshScheduler,
    private val repository: RecipeRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = store.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val refreshState: StateFlow<WorkInfo.State?> = scheduler.nowState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val periodic: StateFlow<WorkInfo?> = scheduler.periodicInfo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cache: StateFlow<CacheInfo> = repository.cacheInfo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CacheInfo(0, 0, null))

    fun toggleCategory(name: String) {
        viewModelScope.launch { store.toggleCategory(name) }
    }

    fun addIngredient(text: String) {
        viewModelScope.launch { store.addIngredient(text) }
    }

    fun removeIngredient(word: String) {
        viewModelScope.launch { store.removeIngredient(word) }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { store.setTheme(mode) }
    }

    fun setMatteGlass(value: Boolean) {
        viewModelScope.launch { store.setMatteGlass(value) }
    }

    fun setWifiOnly(value: Boolean) {
        viewModelScope.launch {
            store.setWifiOnly(value)
            reschedule()
        }
    }

    fun setRefreshMinutes(value: Int) {
        viewModelScope.launch {
            store.setRefreshMinutes(value)
            reschedule()
        }
    }

    fun refreshNow() {
        scheduler.refreshNow()
    }

    fun clearCache() {
        viewModelScope.launch { repository.clearCache() }
    }

    private suspend fun reschedule() {
        val now = store.settings.first()
        scheduler.schedulePeriodic(now.refreshMinutes, now.wifiOnly, replace = true)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                SettingsViewModel(app.container.settings, app.container.scheduler, app.container.repository)
            }
        }
    }
}
