// Архитектура: MVVM, Repository, ViewModel (StateFlow).
// Реализовать категории и поиск. REST API: TheMealDB.

package com.example.recipebook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.model.Category
import com.example.recipebook.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecipesViewModel(
    private val repository: RecipeRepository,
    settings: SettingsRepository
) : ViewModel() {

    private val loaded = MutableStateFlow<Load<List<Category>>>(Load.Loading)

    val categories: StateFlow<Load<List<Category>>> = combine(loaded, settings.settings) { load, prefs ->
        if (load is Load.Ready) {
            Load.Ready(
                load.data.filter { item ->
                    prefs.excludedCategories.none { it.equals(item.name, ignoreCase = true) }
                }
            )
        } else {
            load
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Load.Loading)

    init {
        load()
    }

    fun load() {
        loaded.value = Load.Loading
        viewModelScope.launch {
            loaded.value = runLoad { repository.categories() }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                RecipesViewModel(app.container.repository, app.container.settings)
            }
        }
    }
}
