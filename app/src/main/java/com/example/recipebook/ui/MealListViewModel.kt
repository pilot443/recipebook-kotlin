// Реализовать категории, ингредиенты, поиск. DataStore — для пищевых предпочтений:
// блюда с исключёнными категориями и ингредиентами скрываются из результатов поиска.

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
import com.example.recipebook.data.model.Stamped
import com.example.recipebook.data.model.conflicts
import com.example.recipebook.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ListKind { CATEGORY, SEARCH, INGREDIENT }

data class RawItem(
    val id: String,
    val name: String,
    val thumb: String,
    val category: String,
    val area: String,
    val meal: Meal?
)

data class MealItem(
    val id: String,
    val name: String,
    val thumb: String,
    val category: String,
    val area: String,
    val saved: Boolean
)

data class MealListContent(
    val items: List<MealItem>,
    val hidden: Int
)

class MealListViewModel(
    private val repository: RecipeRepository,
    settings: SettingsRepository,
    val kind: ListKind,
    val value: String
) : ViewModel() {

    private val loaded = MutableStateFlow<Load<List<RawItem>>>(Load.Loading)

    val content: StateFlow<Load<MealListContent>> = combine(
        loaded,
        settings.settings,
        repository.favoriteIds()
    ) { load, prefs, saved ->
        when (load) {
            is Load.Loading -> load
            is Load.Failed -> load
            is Load.Ready -> {
                val visible = load.data.filter { it.meal == null || prefs.conflicts(it.meal).isEmpty() }
                Load.Ready(
                    MealListContent(
                        items = visible.map {
                            MealItem(it.id, it.name, it.thumb, it.category, it.area, it.id in saved)
                        },
                        hidden = load.data.size - visible.size
                    ),
                    load.cachedAt
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Load.Loading)

    init {
        load()
    }

    fun load() {
        loaded.value = Load.Loading
        viewModelScope.launch {
            loaded.value = runLoad { fetch() }
        }
    }

    private suspend fun fetch(): Stamped<List<RawItem>> = when (kind) {
        ListKind.CATEGORY -> repository.byCategory(value).let { result ->
            Stamped(result.value.map { RawItem(it.id, it.name, it.thumb, "", "", null) }, result.cachedAt)
        }
        ListKind.INGREDIENT -> repository.byIngredient(value).let { result ->
            Stamped(result.value.map { RawItem(it.id, it.name, it.thumb, "", "", null) }, result.cachedAt)
        }
        ListKind.SEARCH -> repository.search(value).let { result ->
            Stamped(
                result.value.map { RawItem(it.id, it.name, it.thumb, it.category, it.area, it) },
                result.cachedAt
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                val handle: SavedStateHandle = createSavedStateHandle()
                MealListViewModel(
                    app.container.repository,
                    app.container.settings,
                    ListKind.valueOf(handle.get<String>("kind").orEmpty()),
                    handle.get<String>("value").orEmpty()
                )
            }
        }
    }
}
