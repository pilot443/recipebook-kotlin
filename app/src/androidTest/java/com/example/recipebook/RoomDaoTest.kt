package com.example.recipebook

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.recipebook.data.local.AppDatabase
import com.example.recipebook.data.local.FavoriteDao
import com.example.recipebook.data.local.FavoriteEntity
import com.example.recipebook.data.local.NoteDao
import com.example.recipebook.data.local.NoteEntity
import com.example.recipebook.data.model.Ingredient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var favorites: FavoriteDao
    private lateinit var notes: NoteDao

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        favorites = db.favorites()
        notes = db.notes()
    }

    @After
    fun close() {
        db.close()
    }

    private fun favorite(id: String, name: String, category: String = "Pasta", addedAt: Long = 1L) =
        FavoriteEntity(
            id = id,
            name = name,
            category = category,
            area = "Italian",
            instructions = "Boil",
            thumb = "https://example.com/$id.jpg",
            tags = "Pasta,Quick",
            youtube = null,
            source = null,
            ingredients = listOf(Ingredient("penne", "200g"), Ingredient("garlic", "2 cloves")),
            addedAt = addedAt,
            checkedAt = addedAt
        )

    @Test
    fun favoriteInsertReadAndIngredientsRoundTrip() = runBlocking {
        favorites.insert(favorite("1", "Penne"))
        val saved = favorites.get("1")
        assertNotNull(saved)
        assertEquals(listOf(Ingredient("penne", "200g"), Ingredient("garlic", "2 cloves")), saved!!.ingredients)
        assertEquals(listOf("1"), favorites.ids().first())
    }

    @Test
    fun favoriteUpdateChangesRow() = runBlocking {
        favorites.insert(favorite("1", "Penne"))
        favorites.update(favorite("1", "Penne Arrabiata"))
        assertEquals("Penne Arrabiata", favorites.get("1")!!.name)
    }

    @Test
    fun favoriteDeleteRemovesRow() = runBlocking {
        favorites.insert(favorite("1", "Penne"))
        favorites.delete("1")
        assertNull(favorites.get("1"))
        assertTrue(favorites.all().first().isEmpty())
    }

    @Test
    fun favoritesAreSortedNewestFirstAndSearchable() = runBlocking {
        favorites.insert(favorite("1", "Penne", addedAt = 1))
        favorites.insert(favorite("2", "Beef stew", category = "Beef", addedAt = 2))
        assertEquals(listOf("2", "1"), favorites.all().first().map { it.id })
        assertEquals(listOf("2"), favorites.search("beef").first().map { it.id })
        assertEquals(listOf("1"), favorites.search("PEN").first().map { it.id })
    }

    @Test
    fun noteCreateReadUpdateDelete() = runBlocking {
        val id = notes.insert(NoteEntity(mealId = "1", mealName = "Penne", text = "a", createdAt = 1, updatedAt = 1))
        notes.insert(NoteEntity(mealId = "2", mealName = "Soup", text = "b", createdAt = 2, updatedAt = 2))
        assertEquals(1, notes.forMeal("1").first().size)
        assertEquals(2, notes.all().first().size)

        val saved = notes.get(id)!!
        notes.update(saved.copy(text = "edited", updatedAt = 5))
        assertEquals("edited", notes.get(id)!!.text)
        assertEquals("1", notes.all().first().first().mealId)

        notes.delete(notes.get(id)!!)
        assertNull(notes.get(id))
        assertEquals(1, notes.all().first().size)
    }

    @Test
    fun notesSurviveFavoriteRemoval() = runBlocking {
        favorites.insert(favorite("1", "Penne"))
        notes.insert(NoteEntity(mealId = "1", mealName = "Penne", text = "keep", createdAt = 1, updatedAt = 1))
        favorites.delete("1")
        assertEquals(1, notes.forMeal("1").first().size)
    }
}
