// Режим готовки: рецепт показывается по шагам. Данные берутся из избранного, сети или кэша Room.

package com.example.recipebook.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.model.Meal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CookViewModel(
    private val repository: RecipeRepository,
    private val id: String
) : ViewModel() {

    private val _meal = MutableStateFlow<Load<Meal>>(Load.Loading)
    val meal: StateFlow<Load<Meal>> = _meal

    init {
        load()
    }

    fun load() {
        _meal.value = Load.Loading
        viewModelScope.launch {
            _meal.value = runLoad { repository.meal(id) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                val handle: SavedStateHandle = createSavedStateHandle()
                CookViewModel(app.container.repository, handle.get<String>("id").orEmpty())
            }
        }
    }
}
