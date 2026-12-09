// Раздел «Ещё»: количество заметок и состояние кэша данных (Room).

package com.example.recipebook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.model.CacheInfo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class MoreViewModel(repository: RecipeRepository) : ViewModel() {

    val notesCount: StateFlow<Int> = repository.notes().map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val cache: StateFlow<CacheInfo> = repository.cacheInfo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CacheInfo(0, 0, null))

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                MoreViewModel(app.container.repository)
            }
        }
    }
}
