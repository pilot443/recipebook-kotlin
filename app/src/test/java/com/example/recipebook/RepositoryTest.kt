package com.example.recipebook

import com.example.recipebook.data.DataError
import com.example.recipebook.data.HttpError
import com.example.recipebook.data.NetworkError
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.remote.toMeal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.test.assertFailsWith

class RepositoryTest {

    private val api = FakeApi()
    private val favorites = FakeFavoriteDao()
    private val notes = FakeNoteDao()
    private var clock = 1000L
    private val repository = RecipeRepository(api, favorites, notes) { clock }

    @Test
    fun categoriesAreMapped() = runTest {
        val list = repository.categories()
        assertEquals(listOf("Beef", "Pasta"), list.map { it.name })
    }

    @Test
    fun emptyPreviewsBecomeEmptyList() = runTest {
        api.previews = null
        assertTrue(repository.byCategory("Beef").isEmpty())
    }

    @Test
    fun searchFindsMealsByName() = runTest {
        api.meals["1"] = mealJson("1", "Penne Arrabiata")
        api.meals["2"] = mealJson("2", "Lasagne")
        assertEquals(listOf("Penne Arrabiata"), repository.search("penne").map { it.name })
        assertTrue(repository.search("zzz").isEmpty())
    }

    @Test
    fun ioErrorBecomesNetworkError() = runTest {
        api.failure = IOException("offline")
        assertFailsWith<NetworkError> { repository.categories() }
    }

    @Test
    fun httpErrorKeepsCode() = runTest {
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
        assertEquals("Penne", repository.meal("1").name)
        assertEquals(0, api.lookupCalls)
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
        clock = 5000L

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
    fun notesCreateReadUpdateDelete() = runTest {
        repository.addNote("1", "Penne", "  less salt  ")
        val created = repository.notesFor("1").first().single()
        assertEquals("less salt", created.text)
        assertEquals(1000L, created.createdAt)

        clock = 2000L
        repository.updateNote(created, " more garlic ")
        val updated = repository.notesFor("1").first().single()
        assertEquals("more garlic", updated.text)
        assertEquals(1000L, updated.createdAt)
        assertEquals(2000L, updated.updatedAt)

        assertTrue(repository.notesFor("2").first().isEmpty())
        repository.deleteNote(updated)
        assertTrue(repository.notes().first().isEmpty())
    }
}
