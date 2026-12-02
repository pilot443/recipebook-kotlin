// Room: Полноценные CRUD-операции (создание, чтение, изменение, удаление).

package com.example.recipebook.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
