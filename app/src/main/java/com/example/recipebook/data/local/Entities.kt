// Room: Полноценные CRUD-операции. Room — для избранных рецептов и собственных заметок.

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
