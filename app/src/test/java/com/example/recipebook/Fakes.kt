package com.example.recipebook

import com.example.recipebook.data.local.FavoriteDao
import com.example.recipebook.data.local.FavoriteEntity
import com.example.recipebook.data.local.NoteDao
import com.example.recipebook.data.local.NoteEntity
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
    var failure: Exception? = null
    var lookupCalls = 0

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

fun ingredients(vararg pairs: Pair<String, String>) = pairs.map { Ingredient(it.first, it.second) }
