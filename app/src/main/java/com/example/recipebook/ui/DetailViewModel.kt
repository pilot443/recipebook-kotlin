// Реализовать ингредиенты, инструкции и избранное.
// Room — для избранных рецептов, собственных заметок (CRUD) и списка покупок.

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
import com.example.recipebook.data.model.Note
import com.example.recipebook.data.model.conflicts
import com.example.recipebook.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val meal: Load<Meal> = Load.Loading,
    val favorite: Boolean = false,
    val notes: List<Note> = emptyList(),
    val conflicts: List<String> = emptyList()
)

class DetailViewModel(
    private val repository: RecipeRepository,
    settings: SettingsRepository,
    private val id: String
) : ViewModel() {

    private val meal = MutableStateFlow<Load<Meal>>(Load.Loading)

    private val _added = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val added: SharedFlow<Int> = _added

    val uiState: StateFlow<DetailUiState> = combine(
        meal,
        repository.favoriteIds(),
        repository.notesFor(id),
        settings.settings
    ) { load, saved, notes, prefs ->
        DetailUiState(
            meal = load,
            favorite = id in saved,
            notes = notes,
            conflicts = if (load is Load.Ready) prefs.conflicts(load.data) else emptyList()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailUiState())

    init {
        load()
    }

    fun load() {
        meal.value = Load.Loading
        viewModelScope.launch {
            meal.value = runLoad { repository.meal(id) }
        }
    }

    fun toggleFavorite() {
        val current = (meal.value as? Load.Ready)?.data ?: return
        viewModelScope.launch {
            if (uiState.value.favorite) repository.removeFavorite(current.id)
            else repository.addFavorite(current)
        }
    }

    fun addNote(text: String) {
        val current = (meal.value as? Load.Ready)?.data ?: return
        if (text.isBlank()) return
        viewModelScope.launch { repository.addNote(current.id, current.name, text) }
    }

    fun updateNote(note: Note, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch { repository.updateNote(note, text) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun addAllToShopping() {
        val current = (meal.value as? Load.Ready)?.data ?: return
        viewModelScope.launch { _added.emit(repository.addIngredientsToShopping(current)) }
    }

    fun addOneToShopping(name: String, measure: String) {
        val current = (meal.value as? Load.Ready)?.data ?: return
        viewModelScope.launch {
            val done = repository.addShopping(name, measure, current.id, current.name)
            _added.emit(if (done) 1 else 0)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                val handle: SavedStateHandle = createSavedStateHandle()
                DetailViewModel(
                    app.container.repository,
                    app.container.settings,
                    handle.get<String>("id").orEmpty()
                )
            }
        }
    }
}
