// Room: Полноценные CRUD-операции. Запросы SQL для избранного, заметок, покупок, плана и кэша.

package com.example.recipebook.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun all(): Flow<List<FavoriteEntity>>

    @Query(
        "SELECT * FROM favorites WHERE name LIKE '%' || :query || '%' " +
            "OR category LIKE '%' || :query || '%' OR area LIKE '%' || :query || '%' " +
            "ORDER BY addedAt DESC"
    )
    fun search(query: String): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE id = :id")
    fun observe(id: String): Flow<FavoriteEntity?>

    @Query("SELECT * FROM favorites WHERE id = :id")
    suspend fun get(id: String): FavoriteEntity?

    @Query("SELECT id FROM favorites")
    fun ids(): Flow<List<String>>

    @Query("SELECT * FROM favorites")
    suspend fun snapshot(): List<FavoriteEntity>

    @Query("SELECT * FROM favorites ORDER BY checkedAt ASC LIMIT :limit")
    suspend fun oldest(limit: Int): List<FavoriteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FavoriteEntity)

    @Update
    suspend fun update(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun all(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE mealId = :mealId ORDER BY createdAt DESC")
    fun forMeal(mealId: String): Flow<List<NoteEntity>>

    @Insert
    suspend fun insert(item: NoteEntity): Long

    @Update
    suspend fun update(item: NoteEntity)

    @Delete
    suspend fun delete(item: NoteEntity)

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): NoteEntity?
}

@Dao
interface ShoppingDao {

    @Query("SELECT * FROM shopping_items ORDER BY checked ASC, createdAt ASC, id ASC")
    fun all(): Flow<List<ShoppingEntity>>

    @Insert
    suspend fun insert(item: ShoppingEntity): Long

    @Query(
        "SELECT COUNT(*) FROM shopping_items WHERE name = :name COLLATE NOCASE " +
            "AND IFNULL(mealId, '') = :mealId AND checked = 0"
    )
    suspend fun countOpen(name: String, mealId: String): Int

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("UPDATE shopping_items SET name = :name, measure = :measure WHERE id = :id")
    suspend fun edit(id: Long, name: String, measure: String)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    suspend fun deleteChecked()

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()
}

@Dao
interface PlanDao {

    @Query("SELECT * FROM plan_entries ORDER BY day ASC, slot ASC, id ASC")
    fun all(): Flow<List<PlanEntity>>

    @Insert
    suspend fun insert(item: PlanEntity): Long

    @Query("DELETE FROM plan_entries WHERE day = :day AND slot = :slot")
    suspend fun deleteSlot(day: Int, slot: Int)

    @Query("DELETE FROM plan_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM plan_entries")
    suspend fun deleteAll()
}

@Dao
abstract class CacheDao {

    @Query("SELECT * FROM cached_categories ORDER BY position ASC")
    abstract suspend fun categories(): List<CachedCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCategories(items: List<CachedCategoryEntity>)

    @Query("DELETE FROM cached_categories")
    abstract suspend fun deleteCategories()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putList(list: CachedListEntity)

    @Query("SELECT savedAt FROM cached_lists WHERE listKey = :key")
    abstract suspend fun listStamp(key: String): Long?

    @Query("SELECT * FROM cached_list_items WHERE listKey = :key ORDER BY position ASC")
    abstract suspend fun listItems(key: String): List<CachedListItemEntity>

    @Query(
        "SELECT m.* FROM cached_list_items i JOIN cached_meals m ON m.id = i.mealId " +
            "WHERE i.listKey = :key ORDER BY i.position ASC"
    )
    abstract suspend fun listMeals(key: String): List<CachedMealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertListItems(items: List<CachedListItemEntity>)

    @Query("DELETE FROM cached_list_items WHERE listKey = :key")
    abstract suspend fun deleteListItems(key: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putMeals(items: List<CachedMealEntity>)

    @Query("SELECT * FROM cached_meals WHERE id = :id")
    abstract suspend fun meal(id: String): CachedMealEntity?

    @Query("SELECT * FROM cached_meals WHERE name LIKE '%' || :query || '%' ORDER BY savedAt DESC LIMIT 50")
    abstract suspend fun searchMeals(query: String): List<CachedMealEntity>

    @Query("SELECT * FROM cached_meals WHERE ingredients LIKE '%' || :query || '%' ORDER BY savedAt DESC LIMIT 50")
    abstract suspend fun mealsWithIngredient(query: String): List<CachedMealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putPick(pick: DailyPickEntity)

    @Query("SELECT * FROM daily_pick WHERE day = :day")
    abstract suspend fun pick(day: String): DailyPickEntity?

    @Query("SELECT * FROM daily_pick ORDER BY day DESC LIMIT 1")
    abstract suspend fun lastPick(): DailyPickEntity?

    @Query("SELECT COUNT(*) FROM cached_meals")
    abstract fun mealCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cached_lists")
    abstract fun listCount(): Flow<Int>

    @Query("SELECT MAX(savedAt) FROM cached_lists")
    abstract fun lastSaved(): Flow<Long?>

    @Query("DELETE FROM cached_lists")
    abstract suspend fun deleteLists()

    @Query("DELETE FROM cached_list_items")
    abstract suspend fun deleteAllListItems()

    @Query("DELETE FROM cached_meals")
    abstract suspend fun deleteMeals()

    @Query("DELETE FROM daily_pick")
    abstract suspend fun deletePicks()

    @Query("DELETE FROM cached_lists WHERE savedAt < :before")
    abstract suspend fun deleteOldLists(before: Long)

    @Query("DELETE FROM cached_list_items WHERE listKey NOT IN (SELECT listKey FROM cached_lists)")
    abstract suspend fun deleteOrphanItems()

    @Query("DELETE FROM cached_meals WHERE savedAt < :before AND id NOT IN (SELECT mealId FROM daily_pick)")
    abstract suspend fun deleteOldMeals(before: Long)

    @Transaction
    open suspend fun replaceCategories(items: List<CachedCategoryEntity>, savedAt: Long) {
        deleteCategories()
        insertCategories(items)
        putList(CachedListEntity("categories", savedAt))
    }

    @Transaction
    open suspend fun replaceList(
        key: String,
        items: List<CachedListItemEntity>,
        meals: List<CachedMealEntity>,
        savedAt: Long
    ) {
        putMeals(meals)
        deleteListItems(key)
        insertListItems(items)
        putList(CachedListEntity(key, savedAt))
    }

    @Transaction
    open suspend fun saveMealOfDay(day: String, meal: CachedMealEntity) {
        putMeals(listOf(meal))
        putPick(DailyPickEntity(day, meal.id))
    }

    @Transaction
    open suspend fun purge(before: Long) {
        deleteOldLists(before)
        deleteOrphanItems()
        deleteOldMeals(before)
    }

    @Transaction
    open suspend fun clearAll() {
        deleteCategories()
        deleteAllListItems()
        deleteLists()
        deletePicks()
        deleteMeals()
    }
}
