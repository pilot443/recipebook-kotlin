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

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val excludedCategories: Set<String> = emptySet(),
    val excludedIngredients: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wifiOnly: Boolean = false,
    val refreshHours: Int = 24,
    val lastRefreshAt: Long = 0L,
    val lastRefreshChecked: Int = 0,
    val lastRefreshChanged: Int = 0
)
