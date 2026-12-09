// Room: Полноценные CRUD-операции. База версии 2: кэш ответов сервера, покупки, план недели.

package com.example.recipebook.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.recipebook.data.model.Ingredient
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Database(
    entities = [
        FavoriteEntity::class,
        NoteEntity::class,
        CachedCategoryEntity::class,
        CachedListEntity::class,
        CachedListItemEntity::class,
        CachedMealEntity::class,
        DailyPickEntity::class,
        ShoppingEntity::class,
        PlanEntity::class
    ],
    version = 2
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
    abstract fun notes(): NoteDao
    abstract fun cache(): CacheDao
    abstract fun shopping(): ShoppingDao
    abstract fun plan(): PlanDao
}

class Converters {

    @TypeConverter
    fun fromIngredients(list: List<Ingredient>): String =
        Json.encodeToString(list)

    @TypeConverter
    fun toIngredients(text: String): List<Ingredient> =
        Json.decodeFromString(text)
}
