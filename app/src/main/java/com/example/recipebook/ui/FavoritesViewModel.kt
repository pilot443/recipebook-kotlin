// Реализовать избранное. Room — для избранных рецептов и собственных заметок.

package com.example.recipebook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.conflicts
import com.example.recipebook.data.settings.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoriteItem(
    val meal: Meal,
    val notes: Int,
    val conflicts: List<String>
)

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModel(
    private val repository: RecipeRepository,
    settings: SettingsRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private var removed: Meal? = null

    val items: StateFlow<List<FavoriteItem>> = combine(
        _query.flatMapLatest { repository.favorites(it) },
        repository.notes(),
        settings.settings
    ) { meals, notes, prefs ->
        meals.map { meal ->
            FavoriteItem(
                meal = meal,
                notes = notes.count { it.mealId == meal.id },
                conflicts = prefs.conflicts(meal)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onQueryChange(text: String) {
        _query.value = text
    }

    fun remove(meal: Meal) {
        removed = meal
        viewModelScope.launch { repository.removeFavorite(meal.id) }
    }

    fun undoRemove() {
        val meal = removed ?: return
        removed = null
        viewModelScope.launch { repository.addFavorite(meal) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                FavoritesViewModel(app.container.repository, app.container.settings)
            }
        }
    }
}
