// Room: Полноценные CRUD-операции. Room — для избранных рецептов и собственных заметок.

package com.example.recipebook.data.local

import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.Note

fun FavoriteEntity.toMeal() = Meal(
    id = id,
    name = name,
    category = category,
    area = area,
    instructions = instructions,
    thumb = thumb,
    tags = tags.split(",").filter { it.isNotEmpty() },
    youtube = youtube,
    source = source,
    ingredients = ingredients
)

fun Meal.toEntity(addedAt: Long, checkedAt: Long) = FavoriteEntity(
    id = id,
    name = name,
    category = category,
    area = area,
    instructions = instructions,
    thumb = thumb,
    tags = tags.joinToString(","),
    youtube = youtube,
    source = source,
    ingredients = ingredients,
    addedAt = addedAt,
    checkedAt = checkedAt
)

fun NoteEntity.toNote() = Note(
    id = id,
    mealId = mealId,
    mealName = mealName,
    text = text,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Note.toEntity() = NoteEntity(
    id = id,
    mealId = mealId,
    mealName = mealName,
    text = text,
    createdAt = createdAt,
    updatedAt = updatedAt
)
