// Room: Полноценные CRUD-операции. Room — для избранных рецептов и собственных заметок.

package com.example.recipebook.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.recipebook.data.model.Ingredient
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Database(entities = [FavoriteEntity::class, NoteEntity::class], version = 1)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
    abstract fun notes(): NoteDao
}

class Converters {

    @TypeConverter
    fun fromIngredients(list: List<Ingredient>): String =
        Json.encodeToString(list)

    @TypeConverter
    fun toIngredients(text: String): List<Ingredient> =
        Json.decodeFromString(text)
}
