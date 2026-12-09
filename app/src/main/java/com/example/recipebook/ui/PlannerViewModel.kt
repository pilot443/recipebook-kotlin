// План недели: Room (таблица plan_entries). Блюда выбираются из избранного.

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
import com.example.recipebook.data.model.PlanEntry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlannerViewModel(private val repository: RecipeRepository) : ViewModel() {

    val plan: StateFlow<List<PlanEntry>> = repository.plan()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Meal>> = repository.favorites("")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _added = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val added: SharedFlow<Int> = _added

    fun add(day: Int, slot: Int, meal: Meal) {
        viewModelScope.launch { repository.addToPlan(day, slot, meal) }
    }

    fun remove(id: Long) {
        viewModelScope.launch { repository.removeFromPlan(id) }
    }

    fun clear() {
        viewModelScope.launch { repository.clearPlan() }
    }

    fun toShopping() {
        viewModelScope.launch { _added.emit(repository.planToShopping()) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                PlannerViewModel(app.container.repository)
            }
        }
    }
}
