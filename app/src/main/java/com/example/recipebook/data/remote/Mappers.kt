// Реализовать категории, ингредиенты, инструкции.
// В API ингредиенты приходят плоскими полями strIngredient1..20 и strMeasure1..20.

package com.example.recipebook.data.remote

import com.example.recipebook.data.model.Category
import com.example.recipebook.data.model.Ingredient
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.MealPreview
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

fun CategoryDto.toCategory() = Category(
    id = idCategory,
    name = strCategory,
    thumb = strCategoryThumb,
    description = strCategoryDescription.trim()
)

fun PreviewDto.toPreview() = MealPreview(
    id = idMeal,
    name = strMeal,
    thumb = strMealThumb
)

fun JsonObject.toMeal(): Meal? {
    val id = text("idMeal") ?: return null
    val name = text("strMeal") ?: return null
    val ingredients = (1..20).mapNotNull { n ->
        val ingredient = text("strIngredient$n") ?: return@mapNotNull null
        Ingredient(ingredient, text("strMeasure$n").orEmpty())
    }
    val tags = text("strTags").orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    return Meal(
        id = id,
        name = name,
        category = text("strCategory").orEmpty(),
        area = text("strArea").orEmpty(),
        instructions = text("strInstructions").orEmpty().replace("\r\n", "\n").trim(),
        thumb = text("strMealThumb").orEmpty(),
        tags = tags,
        youtube = text("strYoutube"),
        source = text("strSource"),
        ingredients = ingredients
    )
}

private fun JsonObject.text(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
