package com.example.recipebook

import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.local.CacheDao
import com.example.recipebook.data.local.CachedCategoryEntity
import com.example.recipebook.data.local.CachedListEntity
import com.example.recipebook.data.local.CachedListItemEntity
import com.example.recipebook.data.local.CachedMealEntity
import com.example.recipebook.data.local.DailyPickEntity
import com.example.recipebook.data.local.FavoriteDao
import com.example.recipebook.data.local.FavoriteEntity
import com.example.recipebook.data.local.NoteDao
import com.example.recipebook.data.local.NoteEntity
import com.example.recipebook.data.local.PlanDao
import com.example.recipebook.data.local.PlanEntity
import com.example.recipebook.data.local.ShoppingDao
import com.example.recipebook.data.local.ShoppingEntity
import com.example.recipebook.data.model.Ingredient
import com.example.recipebook.data.remote.CategoriesResponse
import com.example.recipebook.data.remote.CategoryDto
import com.example.recipebook.data.remote.MealsResponse
import com.example.recipebook.data.remote.PreviewDto
import com.example.recipebook.data.remote.PreviewsResponse
import com.example.recipebook.data.remote.RecipeApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun mealJson(
    id: String,
    name: String,
    category: String = "Pasta",
    area: String = "Italian",
    instructions: String = "STEP 1\nBoil water.\n\nSTEP 2\nAdd pasta.",
    ingredients: List<Pair<String, String>> = listOf("penne" to "200g", "garlic" to "2 cloves"),
    youtube: String? = "https://www.youtube.com/watch?v=abc123"
): JsonObject {
    val map = mutableMapOf<String, kotlinx.serialization.json.JsonElement>(
        "idMeal" to JsonPrimitive(id),
        "strMeal" to JsonPrimitive(name),
        "strCategory" to JsonPrimitive(category),
        "strArea" to JsonPrimitive(area),
        "strInstructions" to JsonPrimitive(instructions),
        "strMealThumb" to JsonPrimitive("https://example.com/$id.jpg"),
        "strTags" to JsonPrimitive("Pasta,Quick"),
        "strYoutube" to (youtube?.let { JsonPrimitive(it) } ?: JsonNull),
        "strSource" to JsonNull
    )
    for (n in 1..20) {
        val item = ingredients.getOrNull(n - 1)
        map["strIngredient$n"] = JsonPrimitive(item?.first ?: "")
        map["strMeasure$n"] = JsonPrimitive(item?.second ?: " ")
    }
    return JsonObject(map)
}

class FakeApi : RecipeApi {
    var categoryList = listOf(
        CategoryDto("1", "Beef", "https://example.com/beef.png", "Beef description"),
        CategoryDto("2", "Pasta", "https://example.com/pasta.png", "Pasta description")
    )
    var previews: List<PreviewDto>? = listOf(PreviewDto("10", "Lasagne", "https://example.com/10.jpg"))
    var meals = mutableMapOf<String, JsonObject>()
    var randomMeal: JsonObject? = null
    var failure: Exception? = null
    var lookupCalls = 0
    var randomCalls = 0

    override suspend fun categories(): CategoriesResponse {
        failure?.let { throw it }
        return CategoriesResponse(categoryList)
    }

    override suspend fun byCategory(category: String): PreviewsResponse {
        failure?.let { throw it }
        return PreviewsResponse(previews)
    }

    override suspend fun byIngredient(ingredient: String): PreviewsResponse {
        failure?.let { throw it }
        return PreviewsResponse(previews)
    }

    override suspend fun search(query: String): MealsResponse {
        failure?.let { throw it }
        val found = meals.values.filter { it["strMeal"].toString().contains(query, ignoreCase = true) }
        return MealsResponse(found.ifEmpty { null })
    }

    override suspend fun lookup(id: String): MealsResponse {
        lookupCalls++
        failure?.let { throw it }
        return MealsResponse(meals[id]?.let { listOf(it) })
    }

    override suspend fun random(): MealsResponse {
        randomCalls++
        failure?.let { throw it }
        return MealsResponse(randomMeal?.let { listOf(it) })
    }
}

class FakeFavoriteDao : FavoriteDao {
    val rows = MutableStateFlow<List<FavoriteEntity>>(emptyList())

    override fun all(): Flow<List<FavoriteEntity>> = rows.map { list -> list.sortedByDescending { it.addedAt } }

    override fun search(query: String): Flow<List<FavoriteEntity>> = all().map { list ->
        list.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.area.contains(query, ignoreCase = true)
        }
    }

    override fun observe(id: String): Flow<FavoriteEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun get(id: String): FavoriteEntity? = rows.value.firstOrNull { it.id == id }

    override fun ids(): Flow<List<String>> = rows.map { list -> list.map { it.id } }

    override suspend fun snapshot(): List<FavoriteEntity> = rows.value

    override suspend fun oldest(limit: Int): List<FavoriteEntity> =
        rows.value.sortedBy { it.checkedAt }.take(limit)

    override suspend fun insert(item: FavoriteEntity) {
        rows.value = rows.value.filterNot { it.id == item.id } + item
    }

    override suspend fun update(item: FavoriteEntity) {
        rows.value = rows.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun delete(id: String) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

class FakeNoteDao : NoteDao {
    val rows = MutableStateFlow<List<NoteEntity>>(emptyList())
    private var next = 1L

    override fun all(): Flow<List<NoteEntity>> = rows.map { list -> list.sortedByDescending { it.updatedAt } }

    override fun forMeal(mealId: String): Flow<List<NoteEntity>> =
        rows.map { list -> list.filter { it.mealId == mealId }.sortedByDescending { it.createdAt } }

    override suspend fun insert(item: NoteEntity): Long {
        val saved = item.copy(id = next++)
        rows.value = rows.value + saved
        return saved.id
    }

    override suspend fun update(item: NoteEntity) {
        rows.value = rows.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun delete(item: NoteEntity) {
        rows.value = rows.value.filterNot { it.id == item.id }
    }

    override suspend fun get(id: Long): NoteEntity? = rows.value.firstOrNull { it.id == id }
}

class FakeShoppingDao : ShoppingDao {
    val rows = MutableStateFlow<List<ShoppingEntity>>(emptyList())
    private var next = 1L

    override fun all(): Flow<List<ShoppingEntity>> = rows.map { list ->
        list.sortedWith(compareBy<ShoppingEntity> { it.checked }.thenBy { it.createdAt }.thenBy { it.id })
    }

    override suspend fun insert(item: ShoppingEntity): Long {
        val saved = item.copy(id = next++)
        rows.value = rows.value + saved
        return saved.id
    }

    override suspend fun countOpen(name: String, mealId: String): Int =
        rows.value.count { it.name.equals(name, ignoreCase = true) && (it.mealId ?: "") == mealId && !it.checked }

    override suspend fun setChecked(id: Long, checked: Boolean) {
        rows.value = rows.value.map { if (it.id == id) it.copy(checked = checked) else it }
    }

    override suspend fun edit(id: Long, name: String, measure: String) {
        rows.value = rows.value.map { if (it.id == id) it.copy(name = name, measure = measure) else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun deleteChecked() {
        rows.value = rows.value.filterNot { it.checked }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}

class FakePlanDao : PlanDao {
    val rows = MutableStateFlow<List<PlanEntity>>(emptyList())
    private var next = 1L

    override fun all(): Flow<List<PlanEntity>> = rows.map { list ->
        list.sortedWith(compareBy<PlanEntity> { it.day }.thenBy { it.slot }.thenBy { it.id })
    }

    override suspend fun insert(item: PlanEntity): Long {
        val saved = item.copy(id = next++)
        rows.value = rows.value + saved
        return saved.id
    }

    override suspend fun deleteSlot(day: Int, slot: Int) {
        rows.value = rows.value.filterNot { it.day == day && it.slot == slot }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}

class FakeCacheDao : CacheDao() {
    val categoryRows = mutableListOf<CachedCategoryEntity>()
    val lists = mutableMapOf<String, Long>()
    val listRows = mutableListOf<CachedListItemEntity>()
    val meals = mutableMapOf<String, CachedMealEntity>()
    val picks = mutableMapOf<String, String>()
    private val mealCountFlow = MutableStateFlow(0)
    private val listCountFlow = MutableStateFlow(0)
    private val lastSavedFlow = MutableStateFlow<Long?>(null)

    private fun tick() {
        mealCountFlow.value = meals.size
        listCountFlow.value = lists.size
        lastSavedFlow.value = lists.values.maxOrNull()
    }

    override suspend fun categories(): List<CachedCategoryEntity> = categoryRows.sortedBy { it.position }

    override suspend fun insertCategories(items: List<CachedCategoryEntity>) {
        items.forEach { item ->
            categoryRows.removeAll { it.id == item.id }
            categoryRows += item
        }
    }

    override suspend fun deleteCategories() {
        categoryRows.clear()
    }

    override suspend fun putList(list: CachedListEntity) {
        lists[list.listKey] = list.savedAt
        tick()
    }

    override suspend fun listStamp(key: String): Long? = lists[key]

    override suspend fun listItems(key: String): List<CachedListItemEntity> =
        listRows.filter { it.listKey == key }.sortedBy { it.position }

    override suspend fun listMeals(key: String): List<CachedMealEntity> =
        listItems(key).mapNotNull { meals[it.mealId] }

    override suspend fun insertListItems(items: List<CachedListItemEntity>) {
        items.forEach { item ->
            listRows.removeAll { it.listKey == item.listKey && it.position == item.position }
            listRows += item
        }
    }

    override suspend fun deleteListItems(key: String) {
        listRows.removeAll { it.listKey == key }
    }

    override suspend fun putMeals(items: List<CachedMealEntity>) {
        items.forEach { meals[it.id] = it }
        tick()
    }

    override suspend fun meal(id: String): CachedMealEntity? = meals[id]

    override suspend fun searchMeals(query: String): List<CachedMealEntity> =
        meals.values.filter { it.name.contains(query, ignoreCase = true) }.sortedByDescending { it.savedAt }

    override suspend fun mealsWithIngredient(query: String): List<CachedMealEntity> =
        meals.values.filter { m -> m.ingredients.any { it.name.contains(query, ignoreCase = true) } }
            .sortedByDescending { it.savedAt }

    override suspend fun putPick(pick: DailyPickEntity) {
        picks[pick.day] = pick.mealId
    }

    override suspend fun pick(day: String): DailyPickEntity? = picks[day]?.let { DailyPickEntity(day, it) }

    override suspend fun lastPick(): DailyPickEntity? =
        picks.maxByOrNull { it.key }?.let { DailyPickEntity(it.key, it.value) }

    override fun mealCount(): Flow<Int> = mealCountFlow

    override fun listCount(): Flow<Int> = listCountFlow

    override fun lastSaved(): Flow<Long?> = lastSavedFlow

    override suspend fun deleteLists() {
        lists.clear()
        tick()
    }

    override suspend fun deleteAllListItems() {
        listRows.clear()
    }

    override suspend fun deleteMeals() {
        meals.clear()
        tick()
    }

    override suspend fun deletePicks() {
        picks.clear()
    }

    override suspend fun deleteOldLists(before: Long) {
        lists.entries.removeAll { it.value < before }
        tick()
    }

    override suspend fun deleteOrphanItems() {
        listRows.removeAll { it.listKey !in lists.keys }
    }

    override suspend fun deleteOldMeals(before: Long) {
        meals.entries.removeAll { it.value.savedAt < before && it.key !in picks.values }
        tick()
    }
}

class TestEnv(
    var clock: Long = 1000L,
    var day: String = "2026-12-09"
) {
    val api = FakeApi()
    val favorites = FakeFavoriteDao()
    val notes = FakeNoteDao()
    val cache = FakeCacheDao()
    val shopping = FakeShoppingDao()
    val plan = FakePlanDao()
    val repository = RecipeRepository(
        api = api,
        favoriteDao = favorites,
        noteDao = notes,
        cacheDao = cache,
        shoppingDao = shopping,
        planDao = plan,
        now = { clock },
        today = { day }
    )
}

fun ingredients(vararg pairs: Pair<String, String>) = pairs.map { Ingredient(it.first, it.second) }
