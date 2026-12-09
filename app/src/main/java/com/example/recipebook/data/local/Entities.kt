// Room: Полноценные CRUD-операции. Room — для избранных рецептов, заметок, покупок, плана и кэша данных.

package com.example.recipebook.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.recipebook.data.model.Ingredient

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val area: String,
    val instructions: String,
    val thumb: String,
    val tags: String,
    val youtube: String?,
    val source: String?,
    val ingredients: List<Ingredient>,
    val addedAt: Long,
    val checkedAt: Long
)

@Entity(tableName = "notes", indices = [Index("mealId")])
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealId: String,
    val mealName: String,
    val text: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "cached_categories")
data class CachedCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val thumb: String,
    val description: String,
    val position: Int
)

@Entity(tableName = "cached_lists")
data class CachedListEntity(
    @PrimaryKey val listKey: String,
    val savedAt: Long
)

@Entity(tableName = "cached_list_items", primaryKeys = ["listKey", "position"], indices = [Index("mealId")])
data class CachedListItemEntity(
    val listKey: String,
    val position: Int,
    val mealId: String,
    val name: String,
    val thumb: String
)

@Entity(tableName = "cached_meals")
data class CachedMealEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val area: String,
    val instructions: String,
    val thumb: String,
    val tags: String,
    val youtube: String?,
    val source: String?,
    val ingredients: List<Ingredient>,
    val savedAt: Long
)

@Entity(tableName = "daily_pick")
data class DailyPickEntity(
    @PrimaryKey val day: String,
    val mealId: String
)

@Entity(tableName = "shopping_items", indices = [Index("checked")])
data class ShoppingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val measure: String,
    val mealId: String?,
    val mealName: String?,
    val checked: Boolean,
    val createdAt: Long
)

@Entity(tableName = "plan_entries", indices = [Index("day", "slot")])
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Int,
    val slot: Int,
    val mealId: String,
    val mealName: String,
    val thumb: String,
    val createdAt: Long
)
