// Архитектура: MVVM, Repository, ViewModel.
// Без интернета показываются сохранённые в SQL (Room) данные, а если их нет, ошибка.

package com.example.recipebook.data

import com.example.recipebook.data.local.CacheDao
import com.example.recipebook.data.local.FavoriteDao
import com.example.recipebook.data.local.NoteDao
import com.example.recipebook.data.local.NoteEntity
import com.example.recipebook.data.local.PlanDao
import com.example.recipebook.data.local.PlanEntity
import com.example.recipebook.data.local.ShoppingDao
import com.example.recipebook.data.local.ShoppingEntity
import com.example.recipebook.data.local.toCached
import com.example.recipebook.data.local.toCategory
import com.example.recipebook.data.local.toEntity
import com.example.recipebook.data.local.toEntry
import com.example.recipebook.data.local.toItem
import com.example.recipebook.data.local.toListItem
import com.example.recipebook.data.local.toMeal
import com.example.recipebook.data.local.toNote
import com.example.recipebook.data.local.toPreview
import com.example.recipebook.data.model.CacheInfo
import com.example.recipebook.data.model.Category
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.MealPreview
import com.example.recipebook.data.model.Note
import com.example.recipebook.data.model.PlanEntry
import com.example.recipebook.data.model.RefreshResult
import com.example.recipebook.data.model.ShoppingItem
import com.example.recipebook.data.model.Stamped
import com.example.recipebook.data.remote.RecipeApi
import com.example.recipebook.data.remote.toCategory
import com.example.recipebook.data.remote.toMeal
import com.example.recipebook.data.remote.toPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val REFRESH_LIMIT = 10
const val CACHE_MAX_AGE = 14L * 24 * 60 * 60 * 1000

private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

class RecipeRepository(
    private val api: RecipeApi,
    private val favoriteDao: FavoriteDao,
    private val noteDao: NoteDao,
    private val cacheDao: CacheDao,
    private val shoppingDao: ShoppingDao,
    private val planDao: PlanDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val today: () -> String = ::todayKey
) {

    private suspend fun <T> networkFirst(
        online: suspend () -> T,
        save: suspend (T) -> Unit,
        offline: suspend () -> Stamped<T>?
    ): Stamped<T> {
        val fresh = try {
            online()
        } catch (e: SourceError) {
            return offline() ?: throw e
        }
        save(fresh)
        return Stamped(fresh)
    }

    suspend fun categories(): Stamped<List<Category>> = networkFirst(
        online = { apiCall { api.categories().categories.map { it.toCategory() } } },
        save = { list ->
            cacheDao.replaceCategories(list.mapIndexed { index, item -> item.toCached(index) }, now())
        },
        offline = {
            val rows = cacheDao.categories()
            if (rows.isEmpty()) null
            else Stamped(rows.map { it.toCategory() }, cacheDao.listStamp("categories"))
        }
    )

    suspend fun byCategory(name: String): Stamped<List<MealPreview>> {
        val key = "c:$name"
        return networkFirst(
            online = { apiCall { api.byCategory(name).meals.orEmpty().map { it.toPreview() } } },
            save = { list -> saveList(key, list) },
            offline = { cachedPreviews(key) }
        )
    }

    suspend fun byIngredient(name: String): Stamped<List<MealPreview>> {
        val word = name.trim().replace(" ", "_")
        val key = "i:${word.lowercase()}"
        return networkFirst(
            online = { apiCall { api.byIngredient(word).meals.orEmpty().map { it.toPreview() } } },
            save = { list -> saveList(key, list) },
            offline = {
                cachedPreviews(key) ?: cacheDao.mealsWithIngredient(name.trim())
                    .takeIf { it.isNotEmpty() }
                    ?.let { rows -> Stamped(rows.map { it.toPreview() }, rows.maxOf { it.savedAt }) }
            }
        )
    }

    suspend fun search(query: String): Stamped<List<Meal>> {
        val text = query.trim()
        val key = "s:${text.lowercase()}"
        return networkFirst(
            online = { apiCall { api.search(text).meals.orEmpty().mapNotNull { it.toMeal() } } },
            save = { list ->
                val stamp = now()
                cacheDao.replaceList(
                    key,
                    list.mapIndexed { index, meal -> MealPreview(meal.id, meal.name, meal.thumb).toListItem(key, index) },
                    list.map { it.toCached(stamp) },
                    stamp
                )
            },
            offline = {
                val rows = cacheDao.listMeals(key).ifEmpty { cacheDao.searchMeals(text) }
                if (rows.isEmpty()) null
                else Stamped(rows.map { it.toMeal() }, cacheDao.listStamp(key) ?: rows.maxOf { it.savedAt })
            }
        )
    }

    suspend fun meal(id: String): Stamped<Meal> {
        favoriteDao.get(id)?.let { return Stamped(it.toMeal()) }
        return networkFirst(
            online = {
                apiCall { api.lookup(id).meals.orEmpty().firstNotNullOfOrNull { it.toMeal() } } ?: throw DataError()
            },
            save = { cacheDao.putMeals(listOf(it.toCached(now()))) },
            offline = { cacheDao.meal(id)?.let { Stamped(it.toMeal(), it.savedAt) } }
        )
    }

    suspend fun mealOfDay(): Stamped<Meal> {
        val day = today()
        cacheDao.pick(day)?.let { pick ->
            cacheDao.meal(pick.mealId)?.let { return Stamped(it.toMeal()) }
        }
        return networkFirst(
            online = {
                apiCall { api.random().meals.orEmpty().firstNotNullOfOrNull { it.toMeal() } } ?: throw DataError()
            },
            save = { cacheDao.saveMealOfDay(day, it.toCached(now())) },
            offline = {
                cacheDao.lastPick()?.let { pick ->
                    cacheDao.meal(pick.mealId)?.let { Stamped(it.toMeal(), it.savedAt) }
                }
            }
        )
    }

    private suspend fun saveList(key: String, list: List<MealPreview>) {
        cacheDao.replaceList(
            key,
            list.mapIndexed { index, item -> item.toListItem(key, index) },
            emptyList(),
            now()
        )
    }

    private suspend fun cachedPreviews(key: String): Stamped<List<MealPreview>>? {
        val stamp = cacheDao.listStamp(key) ?: return null
        return Stamped(cacheDao.listItems(key).map { it.toPreview() }, stamp)
    }

    fun cacheInfo(): Flow<CacheInfo> =
        combine(cacheDao.mealCount(), cacheDao.listCount(), cacheDao.lastSaved(), ::CacheInfo)

    suspend fun clearCache() {
        cacheDao.clearAll()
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

    suspend fun refreshFavorites(limit: Int = REFRESH_LIMIT): RefreshResult {
        val saved = favoriteDao.oldest(limit)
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
        cacheDao.purge(now() - CACHE_MAX_AGE)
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

    fun shopping(): Flow<List<ShoppingItem>> = shoppingDao.all().map { list -> list.map { it.toItem() } }

    suspend fun addShopping(
        name: String,
        measure: String = "",
        mealId: String? = null,
        mealName: String? = null
    ): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        if (shoppingDao.countOpen(clean, mealId.orEmpty()) > 0) return false
        shoppingDao.insert(
            ShoppingEntity(
                name = clean,
                measure = measure.trim(),
                mealId = mealId,
                mealName = mealName,
                checked = false,
                createdAt = now()
            )
        )
        return true
    }

    suspend fun addIngredientsToShopping(meal: Meal): Int =
        meal.ingredients.count { addShopping(it.name, it.measure, meal.id, meal.name) }

    suspend fun setShoppingChecked(id: Long, checked: Boolean) {
        shoppingDao.setChecked(id, checked)
    }

    suspend fun editShopping(id: Long, name: String, measure: String) {
        if (name.isBlank()) return
        shoppingDao.edit(id, name.trim(), measure.trim())
    }

    suspend fun deleteShopping(id: Long) {
        shoppingDao.delete(id)
    }

    suspend fun clearBought() {
        shoppingDao.deleteChecked()
    }

    suspend fun clearShopping() {
        shoppingDao.deleteAll()
    }

    fun plan(): Flow<List<PlanEntry>> = planDao.all().map { list -> list.map { it.toEntry() } }

    suspend fun addToPlan(day: Int, slot: Int, meal: Meal) {
        planDao.deleteSlot(day, slot)
        planDao.insert(
            PlanEntity(
                day = day,
                slot = slot,
                mealId = meal.id,
                mealName = meal.name,
                thumb = meal.thumb,
                createdAt = now()
            )
        )
    }

    suspend fun removeFromPlan(id: Long) {
        planDao.delete(id)
    }

    suspend fun clearPlan() {
        planDao.deleteAll()
    }

    suspend fun planToShopping(): Int {
        val ids = planDao.all().first().map { it.mealId }.distinct()
        var added = 0
        ids.forEach { id ->
            val meal = try {
                meal(id).value
            } catch (e: SourceError) {
                null
            }
            if (meal != null) added += addIngredientsToShopping(meal)
        }
        return added
    }
}
