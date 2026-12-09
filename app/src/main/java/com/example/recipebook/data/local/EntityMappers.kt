// Room: Полноценные CRUD-операции. Преобразование таблиц в модели и обратно.

package com.example.recipebook.data.local

import com.example.recipebook.data.model.Category
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.MealPreview
import com.example.recipebook.data.model.Note
import com.example.recipebook.data.model.PlanEntry
import com.example.recipebook.data.model.ShoppingItem

private fun String.toTags(): List<String> = split(",").filter { it.isNotEmpty() }

fun FavoriteEntity.toMeal() = Meal(
    id = id,
    name = name,
    category = category,
    area = area,
    instructions = instructions,
    thumb = thumb,
    tags = tags.toTags(),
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

fun CachedMealEntity.toMeal() = Meal(
    id = id,
    name = name,
    category = category,
    area = area,
    instructions = instructions,
    thumb = thumb,
    tags = tags.toTags(),
    youtube = youtube,
    source = source,
    ingredients = ingredients
)

fun Meal.toCached(savedAt: Long) = CachedMealEntity(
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
    savedAt = savedAt
)

fun CachedCategoryEntity.toCategory() = Category(
    id = id,
    name = name,
    thumb = thumb,
    description = description
)

fun Category.toCached(position: Int) = CachedCategoryEntity(
    id = id,
    name = name,
    thumb = thumb,
    description = description,
    position = position
)

fun CachedListItemEntity.toPreview() = MealPreview(id = mealId, name = name, thumb = thumb)

fun CachedMealEntity.toPreview() = MealPreview(id = id, name = name, thumb = thumb)

fun MealPreview.toListItem(key: String, position: Int) = CachedListItemEntity(
    listKey = key,
    position = position,
    mealId = id,
    name = name,
    thumb = thumb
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

fun ShoppingEntity.toItem() = ShoppingItem(
    id = id,
    name = name,
    measure = measure,
    mealId = mealId,
    mealName = mealName,
    checked = checked,
    createdAt = createdAt
)

fun PlanEntity.toEntry() = PlanEntry(
    id = id,
    day = day,
    slot = slot,
    mealId = mealId,
    mealName = mealName,
    thumb = thumb
)
