package com.example.recipebook

import com.example.recipebook.data.CACHE_MAX_AGE
import com.example.recipebook.data.DataError
import com.example.recipebook.data.HttpError
import com.example.recipebook.data.NetworkError
import com.example.recipebook.data.REFRESH_LIMIT
import com.example.recipebook.data.local.toEntity
import com.example.recipebook.data.remote.toMeal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.test.assertFailsWith

class RepositoryTest {

    private val env = TestEnv()
    private val api = env.api
    private val favorites = env.favorites
    private val repository = env.repository

    @Test
    fun categoriesAreMapped() = runTest {
        val list = repository.categories()
        assertEquals(listOf("Beef", "Pasta"), list.value.map { it.name })
        assertNull(list.cachedAt)
    }

    @Test
    fun emptyPreviewsBecomeEmptyList() = runTest {
        api.previews = null
        assertTrue(repository.byCategory("Beef").value.isEmpty())
    }

    @Test
    fun searchFindsMealsByName() = runTest {
        api.meals["1"] = mealJson("1", "Penne Arrabiata")
        api.meals["2"] = mealJson("2", "Lasagne")
        assertEquals(listOf("Penne Arrabiata"), repository.search("penne").value.map { it.name })
        assertTrue(repository.search("zzz").value.isEmpty())
    }

    @Test
    fun ioErrorBecomesNetworkErrorWhenNothingIsSaved() = runTest {
        api.failure = IOException("offline")
        assertFailsWith<NetworkError> { repository.categories() }
    }

    @Test
    fun httpErrorKeepsCodeWhenNothingIsSaved() = runTest {
        api.failure = HttpException(Response.error<Any>(503, "".toResponseBody()))
        val error = assertFailsWith<HttpError> { repository.categories() }
        assertEquals(503, error.code)
    }

    @Test
    fun missingMealBecomesDataError() = runTest {
        assertFailsWith<DataError> { repository.meal("404") }
    }

    @Test
    fun savedMealIsReadFromRoomWithoutNetwork() = runTest {
        val meal = mealJson("1", "Penne").toMeal()!!
        repository.addFavorite(meal)
        api.failure = IOException("offline")
        assertEquals("Penne", repository.meal("1").value.name)
        assertEquals(0, api.lookupCalls)
    }

    @Test
    fun categoriesComeFromSqlCacheWhenOffline() = runTest {
        repository.categories()
        env.clock = 5000L
        api.failure = IOException("offline")
        val offline = repository.categories()
        assertEquals(listOf("Beef", "Pasta"), offline.value.map { it.name })
        assertEquals(1000L, offline.cachedAt)
    }

    @Test
    fun categoryListComesFromSqlCacheWhenOffline() = runTest {
        repository.byCategory("Pasta")
        api.failure = HttpException(Response.error<Any>(503, "".toResponseBody()))
        val offline = repository.byCategory("Pasta")
        assertEquals(listOf("Lasagne"), offline.value.map { it.name })
        assertEquals(1000L, offline.cachedAt)
        assertFailsWith<HttpError> { repository.byCategory("Beef") }
    }

    @Test
    fun freshDataReplacesOldCacheRows() = runTest {
        repository.byCategory("Pasta")
        api.previews = listOf(
            com.example.recipebook.data.remote.PreviewDto("11", "Carbonara", "https://example.com/11.jpg")
        )
        env.clock = 3000L
        repository.byCategory("Pasta")
        api.failure = IOException("offline")
        val offline = repository.byCategory("Pasta")
        assertEquals(listOf("Carbonara"), offline.value.map { it.name })
        assertEquals(3000L, offline.cachedAt)
    }

    @Test
    fun searchOfflineFindsAnythingAlreadyLoaded() = runTest {
        api.meals["1"] = mealJson("1", "Penne Arrabiata")
        api.meals["2"] = mealJson("2", "Penne Bake")
        repository.search("penne")
        api.failure = IOException("offline")

        val same = repository.search("penne")
        assertEquals(listOf("Penne Arrabiata", "Penne Bake"), same.value.map { it.name })
        assertEquals(1000L, same.cachedAt)

        val other = repository.search("arrab")
        assertEquals(listOf("Penne Arrabiata"), other.value.map { it.name })
        assertFailsWith<NetworkError> { repository.search("pizza") }
    }

    @Test
    fun ingredientSearchOfflineUsesSavedMeals() = runTest {
        api.meals["1"] = mealJson("1", "Penne", ingredients = listOf("garlic" to "2"))
        repository.search("penne")
        api.failure = IOException("offline")
        val offline = repository.byIngredient("garlic")
        assertEquals(listOf("Penne"), offline.value.map { it.name })
        assertTrue(offline.cachedAt != null)
    }

    @Test
    fun openedMealIsSavedAndReadOffline() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        assertNull(repository.meal("1").cachedAt)
        api.failure = IOException("offline")
        val offline = repository.meal("1")
        assertEquals("Penne", offline.value.name)
        assertEquals(1000L, offline.cachedAt)
    }

    @Test
    fun mealOfDayIsRequestedOncePerDay() = runTest {
        api.randomMeal = mealJson("7", "Soup")
        assertEquals("Soup", repository.mealOfDay().value.name)
        api.randomMeal = mealJson("8", "Stew")
        assertEquals("Soup", repository.mealOfDay().value.name)
        assertEquals(1, api.randomCalls)

        env.day = "2026-12-10"
        assertEquals("Stew", repository.mealOfDay().value.name)
        assertEquals(2, api.randomCalls)
    }

    @Test
    fun mealOfDayOfflineShowsLastSavedOne() = runTest {
        api.randomMeal = mealJson("7", "Soup")
        repository.mealOfDay()
        env.day = "2026-12-11"
        api.failure = IOException("offline")
        val offline = repository.mealOfDay()
        assertEquals("Soup", offline.value.name)
        assertEquals(1000L, offline.cachedAt)
    }

    @Test
    fun mealOfDayOfflineWithoutSavedOneFails() = runTest {
        api.failure = IOException("offline")
        assertFailsWith<NetworkError> { repository.mealOfDay() }
    }

    @Test
    fun cacheInfoCountsAndClearCacheKeepsUserData() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        repository.categories()
        repository.search("penne")
        repository.addNote("1", "Penne", "keep")
        repository.addFavorite(mealJson("1", "Penne").toMeal()!!)
        repository.addShopping("milk")

        val info = repository.cacheInfo().first()
        assertEquals(1, info.meals)
        assertEquals(2, info.lists)
        assertEquals(1000L, info.lastSavedAt)

        repository.clearCache()
        val empty = repository.cacheInfo().first()
        assertEquals(0, empty.meals)
        assertEquals(0, empty.lists)
        assertNull(empty.lastSavedAt)
        assertEquals(1, favorites.rows.value.size)
        assertEquals(1, env.notes.rows.value.size)
        assertEquals(1, env.shopping.rows.value.size)
    }

    @Test
    fun favoritesAddRemoveAndSearch() = runTest {
        repository.addFavorite(mealJson("1", "Penne").toMeal()!!)
        repository.addFavorite(mealJson("2", "Lasagne", category = "Beef", area = "British").toMeal()!!)
        assertEquals(setOf("1", "2"), repository.favoriteIds().first())
        assertEquals(listOf("Lasagne"), repository.favorites("brit").first().map { it.name })
        repository.removeFavorite("1")
        assertEquals(setOf("2"), repository.favoriteIds().first())
    }

    @Test
    fun refreshUpdatesChangedMealAndKeepsAddedAt() = runTest {
        api.meals["1"] = mealJson("1", "Penne", instructions = "Old text")
        repository.addFavorite(api.meals["1"]!!.toMeal()!!)
        api.meals["1"] = mealJson("1", "Penne", instructions = "New text")
        env.clock = 5000L

        val result = repository.refreshFavorites()

        assertEquals(1, result.checked)
        assertEquals(1, result.changed)
        val row = favorites.rows.value.single()
        assertEquals("New text", row.instructions)
        assertEquals(1000L, row.addedAt)
        assertEquals(5000L, row.checkedAt)
    }

    @Test
    fun refreshWithoutChangesCountsZero() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        repository.addFavorite(api.meals["1"]!!.toMeal()!!)
        val result = repository.refreshFavorites()
        assertEquals(1, result.checked)
        assertEquals(0, result.changed)
    }

    @Test
    fun refreshFailsWithNetworkErrorWhenOffline() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        repository.addFavorite(api.meals["1"]!!.toMeal()!!)
        api.failure = IOException("offline")
        assertFailsWith<NetworkError> { repository.refreshFavorites() }
    }

    @Test
    fun refreshIsShortAndTakesTheOldestFirst() = runTest {
        for (n in 1..(REFRESH_LIMIT + 3)) {
            val meal = mealJson("$n", "Meal $n").toMeal()!!
            api.meals["$n"] = mealJson("$n", "Meal $n")
            favorites.insert(meal.toEntity(addedAt = n.toLong(), checkedAt = n.toLong()))
        }
        env.clock = 9000L

        val result = repository.refreshFavorites()

        assertEquals(REFRESH_LIMIT, result.checked)
        assertEquals(REFRESH_LIMIT, api.lookupCalls)
        val untouched = favorites.rows.value.filter { it.checkedAt != 9000L }.map { it.id.toInt() }.sorted()
        assertEquals(listOf(11, 12, 13), untouched)
    }

    @Test
    fun refreshDropsOldCacheButKeepsFreshOne() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        repository.search("penne")
        env.clock = 1000L + CACHE_MAX_AGE + 1
        repository.categories()

        repository.refreshFavorites()

        assertEquals(1, env.cache.lists.size)
        assertTrue(env.cache.lists.containsKey("categories"))
        assertTrue(env.cache.meals.isEmpty())
    }

    @Test
    fun notesCreateReadUpdateDelete() = runTest {
        repository.addNote("1", "Penne", "  less salt  ")
        val created = repository.notesFor("1").first().single()
        assertEquals("less salt", created.text)
        assertEquals(1000L, created.createdAt)

        env.clock = 2000L
        repository.updateNote(created, " more garlic ")
        val updated = repository.notesFor("1").first().single()
        assertEquals("more garlic", updated.text)
        assertEquals(1000L, updated.createdAt)
        assertEquals(2000L, updated.updatedAt)

        assertTrue(repository.notesFor("2").first().isEmpty())
        repository.deleteNote(updated)
        assertTrue(repository.notes().first().isEmpty())
    }

    @Test
    fun shoppingCreateReadUpdateDelete() = runTest {
        assertTrue(repository.addShopping("  Milk ", "1 l"))
        assertFalse(repository.addShopping("   "))
        val item = repository.shopping().first().single()
        assertEquals("Milk", item.name)
        assertEquals("1 l", item.measure)
        assertFalse(item.checked)

        repository.editShopping(item.id, "Oat milk", "2 l")
        repository.editShopping(item.id, "  ", "3 l")
        assertEquals("Oat milk", repository.shopping().first().single().name)

        repository.setShoppingChecked(item.id, true)
        assertTrue(repository.shopping().first().single().checked)

        repository.deleteShopping(item.id)
        assertTrue(repository.shopping().first().isEmpty())
    }

    @Test
    fun shoppingDoesNotDuplicateOpenItemsOfTheSameRecipe() = runTest {
        assertTrue(repository.addShopping("garlic", "1", "1", "Penne"))
        assertFalse(repository.addShopping("Garlic", "2", "1", "Penne"))
        assertTrue(repository.addShopping("garlic", "1", "2", "Soup"))
        assertEquals(2, repository.shopping().first().size)
    }

    @Test
    fun shoppingKeepsBoughtAtTheEndAndClearsThem() = runTest {
        repository.addShopping("a")
        env.clock = 2000L
        repository.addShopping("b")
        val first = repository.shopping().first().first()
        repository.setShoppingChecked(first.id, true)
        assertEquals(listOf("b", "a"), repository.shopping().first().map { it.name })

        repository.clearBought()
        assertEquals(listOf("b"), repository.shopping().first().map { it.name })
        repository.clearShopping()
        assertTrue(repository.shopping().first().isEmpty())
    }

    @Test
    fun recipeIngredientsGoToShoppingList() = runTest {
        val meal = mealJson("1", "Penne", ingredients = listOf("penne" to "200g", "garlic" to "2")).toMeal()!!
        assertEquals(2, repository.addIngredientsToShopping(meal))
        assertEquals(0, repository.addIngredientsToShopping(meal))
        val saved = repository.shopping().first()
        assertEquals(setOf("penne", "garlic"), saved.map { it.name }.toSet())
        assertEquals("Penne", saved.first().mealName)
    }

    @Test
    fun planAddReplaceRemoveAndClear() = runTest {
        val penne = mealJson("1", "Penne").toMeal()!!
        val soup = mealJson("2", "Soup").toMeal()!!
        repository.addToPlan(0, 1, penne)
        repository.addToPlan(0, 1, soup)
        repository.addToPlan(2, 0, penne)

        val plan = repository.plan().first()
        assertEquals(2, plan.size)
        assertEquals("Soup", plan.first { it.day == 0 && it.slot == 1 }.mealName)

        repository.removeFromPlan(plan.first { it.day == 2 }.id)
        assertEquals(1, repository.plan().first().size)
        repository.clearPlan()
        assertTrue(repository.plan().first().isEmpty())
    }

    @Test
    fun planIngredientsGoToShoppingOncePerRecipe() = runTest {
        api.meals["1"] = mealJson("1", "Penne", ingredients = listOf("penne" to "200g", "garlic" to "2"))
        api.meals["2"] = mealJson("2", "Soup", ingredients = listOf("water" to "1 l"))
        val penne = api.meals["1"]!!.toMeal()!!
        val soup = api.meals["2"]!!.toMeal()!!
        repository.addToPlan(0, 0, penne)
        repository.addToPlan(1, 1, penne)
        repository.addToPlan(2, 2, soup)

        assertEquals(3, repository.planToShopping())
        assertEquals(0, repository.planToShopping())
        assertEquals(3, repository.shopping().first().size)
    }

    @Test
    fun planToShoppingSkipsRecipesThatCannotBeLoaded() = runTest {
        repository.addToPlan(0, 0, mealJson("1", "Penne").toMeal()!!)
        api.failure = IOException("offline")
        assertEquals(0, repository.planToShopping())
    }
}
