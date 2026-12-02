// Архитектура: MVVM, Repository, ViewModel.
// Реализовать категории, ингредиенты, инструкции, поиск и избранное.

package com.example.recipebook.data

import com.example.recipebook.data.local.FavoriteDao
import com.example.recipebook.data.local.NoteDao
import com.example.recipebook.data.local.NoteEntity
import com.example.recipebook.data.local.toEntity
import com.example.recipebook.data.local.toMeal
import com.example.recipebook.data.local.toNote
import com.example.recipebook.data.model.Category
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.MealPreview
import com.example.recipebook.data.model.Note
import com.example.recipebook.data.model.RefreshResult
import com.example.recipebook.data.remote.RecipeApi
import com.example.recipebook.data.remote.toCategory
import com.example.recipebook.data.remote.toMeal
import com.example.recipebook.data.remote.toPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RecipeRepository(
    private val api: RecipeApi,
    private val favoriteDao: FavoriteDao,
    private val noteDao: NoteDao,
    private val now: () -> Long = System::currentTimeMillis
) {

    suspend fun categories(): List<Category> = apiCall {
        api.categories().categories.map { it.toCategory() }
    }

    suspend fun byCategory(name: String): List<MealPreview> = apiCall {
        api.byCategory(name).meals.orEmpty().map { it.toPreview() }
    }

    suspend fun byIngredient(name: String): List<MealPreview> = apiCall {
        api.byIngredient(name.trim().replace(" ", "_")).meals.orEmpty().map { it.toPreview() }
    }

    suspend fun search(query: String): List<Meal> = apiCall {
        api.search(query.trim()).meals.orEmpty().mapNotNull { it.toMeal() }
    }

    suspend fun meal(id: String): Meal {
        favoriteDao.get(id)?.let { return it.toMeal() }
        return apiCall { api.lookup(id).meals.orEmpty().firstNotNullOfOrNull { it.toMeal() } }
            ?: throw DataError()
    }

    fun favorites(query: String): Flow<List<Meal>> {
        val source = if (query.isBlank()) favoriteDao.all() else favoriteDao.search(query.trim())
        return source.map { list -> list.map { it.toMeal() } }
    }

    fun favoriteIds(): Flow<Set<String>> = favoriteDao.ids().map { it.toSet() }

    suspend fun addFavorite(meal: Meal) {
        val time = now()
        favoriteDao.insert(meal.toEntity(addedAt = time, checkedAt = time))
    }

    suspend fun removeFavorite(id: String) {
        favoriteDao.delete(id)
    }

    suspend fun refreshFavorites(): RefreshResult {
        val saved = favoriteDao.snapshot()
        var changed = 0
        saved.forEach { old ->
            val fresh = try {
                apiCall { api.lookup(old.id).meals.orEmpty().firstNotNullOfOrNull { it.toMeal() } }
            } catch (e: DataError) {
                null
            }
            if (fresh != null) {
                val updated = fresh.toEntity(addedAt = old.addedAt, checkedAt = now())
                if (fresh != old.toMeal()) changed++
                favoriteDao.update(updated)
            }
        }
        return RefreshResult(checked = saved.size, changed = changed)
    }

    fun notes(): Flow<List<Note>> = noteDao.all().map { list -> list.map { it.toNote() } }

    fun notesFor(mealId: String): Flow<List<Note>> =
        noteDao.forMeal(mealId).map { list -> list.map { it.toNote() } }

    suspend fun addNote(mealId: String, mealName: String, text: String) {
        val time = now()
        noteDao.insert(
            NoteEntity(
                mealId = mealId,
                mealName = mealName,
                text = text.trim(),
                createdAt = time,
                updatedAt = time
            )
        )
    }

    suspend fun updateNote(note: Note, text: String) {
        noteDao.update(note.toEntity().copy(text = text.trim(), updatedAt = now()))
    }

    suspend fun deleteNote(note: Note) {
        noteDao.delete(note.toEntity())
    }
}
