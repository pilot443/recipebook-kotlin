// Реализовать категории: названия категорий TheMealDB показываются по-русски.

package com.example.recipebook.ui

private val categoryNames = mapOf(
    "Beef" to "Говядина",
    "Breakfast" to "Завтрак",
    "Chicken" to "Курица",
    "Dessert" to "Десерт",
    "Goat" to "Козлятина",
    "Lamb" to "Баранина",
    "Miscellaneous" to "Разное",
    "Pasta" to "Паста",
    "Pork" to "Свинина",
    "Seafood" to "Морепродукты",
    "Side" to "Гарниры",
    "Starter" to "Закуски",
    "Vegan" to "Веганское",
    "Vegetarian" to "Вегетарианское"
)

val knownCategories: List<String> = categoryNames.keys.toList()

fun categoryLabel(name: String): String = categoryNames[name] ?: name
