// Список покупок: Room (таблица shopping_items), полный CRUD: добавить, изменить, отметить, удалить.

package com.example.recipebook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.model.ShoppingItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingViewModel(private val repository: RecipeRepository) : ViewModel() {

    val items: StateFlow<List<ShoppingItem>> = repository.shopping()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(name: String, measure: String = "") {
        viewModelScope.launch { repository.addShopping(name, measure) }
    }

    fun setChecked(item: ShoppingItem, checked: Boolean) {
        viewModelScope.launch { repository.setShoppingChecked(item.id, checked) }
    }

    fun edit(item: ShoppingItem, name: String, measure: String) {
        viewModelScope.launch { repository.editShopping(item.id, name, measure) }
    }

    fun delete(item: ShoppingItem) {
        viewModelScope.launch { repository.deleteShopping(item.id) }
    }

    fun clearBought() {
        viewModelScope.launch { repository.clearBought() }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearShopping() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as RecipeApplication
                ShoppingViewModel(app.container.repository)
            }
        }
    }
}
