// Вариант 25: «Каталог полезных рецептов».
// Реализовать категории, ингредиенты, инструкции, поиск и избранное.

package com.example.recipebook.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Ingredient(
    val name: String,
    val measure: String
)

data class Category(
    val id: String,
    val name: String,
    val thumb: String,
    val description: String
)

data class MealPreview(
    val id: String,
    val name: String,
    val thumb: String
)

data class Meal(
    val id: String,
    val name: String,
    val category: String,
    val area: String,
    val instructions: String,
    val thumb: String,
    val tags: List<String>,
    val youtube: String?,
    val source: String?,
    val ingredients: List<Ingredient>
)

data class Note(
    val id: Long,
    val mealId: String,
    val mealName: String,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class ShoppingItem(
    val id: Long,
    val name: String,
    val measure: String,
    val mealId: String?,
    val mealName: String?,
    val checked: Boolean,
    val createdAt: Long
)

data class PlanEntry(
    val id: Long,
    val day: Int,
    val slot: Int,
    val mealId: String,
    val mealName: String,
    val thumb: String
)

data class Stamped<out T>(
    val value: T,
    val cachedAt: Long? = null
)

data class CacheInfo(
    val meals: Int,
    val lists: Int,
    val lastSavedAt: Long?
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val excludedCategories: Set<String> = emptySet(),
    val excludedIngredients: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val matteGlass: Boolean = false,
    val wifiOnly: Boolean = false,
    val refreshMinutes: Int = 1440,
    val lastRefreshAt: Long = 0L,
    val lastRefreshChecked: Int = 0,
    val lastRefreshChanged: Int = 0
)

data class RefreshResult(
    val checked: Int,
    val changed: Int
)

fun AppSettings.conflicts(meal: Meal): List<String> {
    val found = mutableListOf<String>()
    if (excludedCategories.any { it.equals(meal.category, ignoreCase = true) }) {
        found += meal.category
    }
    excludedIngredients.forEach { word ->
        if (meal.ingredients.any { it.name.contains(word, ignoreCase = true) }) {
            found += word
        }
    }
    return found
}
