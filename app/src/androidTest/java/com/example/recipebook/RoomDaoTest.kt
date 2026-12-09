package com.example.recipebook

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.recipebook.data.local.AppDatabase
import com.example.recipebook.data.local.CacheDao
import com.example.recipebook.data.local.CachedListItemEntity
import com.example.recipebook.data.local.CachedMealEntity
import com.example.recipebook.data.local.PlanDao
import com.example.recipebook.data.local.PlanEntity
import com.example.recipebook.data.local.ShoppingDao
import com.example.recipebook.data.local.ShoppingEntity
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
    private lateinit var cache: CacheDao
    private lateinit var shopping: ShoppingDao
    private lateinit var plan: PlanDao

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        favorites = db.favorites()
        notes = db.notes()
        cache = db.cache()
        shopping = db.shopping()
        plan = db.plan()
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

    private fun cachedMeal(id: String, name: String, savedAt: Long = 1L, ingredient: String = "garlic") =
        CachedMealEntity(
            id = id,
            name = name,
            category = "Pasta",
            area = "Italian",
            instructions = "Boil",
            thumb = "t",
            tags = "",
            youtube = null,
            source = null,
            ingredients = listOf(Ingredient(ingredient, "1")),
            savedAt = savedAt
        )

    @Test
    fun shoppingCreateReadUpdateDelete() = runBlocking {
        val id = shopping.insert(
            ShoppingEntity(name = "Milk", measure = "1 l", mealId = null, mealName = null, checked = false, createdAt = 1)
        )
        shopping.insert(
            ShoppingEntity(name = "Eggs", measure = "", mealId = "1", mealName = "Penne", checked = false, createdAt = 2)
        )
        assertEquals(listOf("Milk", "Eggs"), shopping.all().first().map { it.name })

        shopping.setChecked(id, true)
        assertEquals(listOf("Eggs", "Milk"), shopping.all().first().map { it.name })
        assertEquals(0, shopping.countOpen("milk", ""))
        assertEquals(1, shopping.countOpen("EGGS", "1"))

        shopping.edit(id, "Oat milk", "2 l")
        assertEquals("Oat milk", shopping.all().first().last().name)

        shopping.deleteChecked()
        assertEquals(listOf("Eggs"), shopping.all().first().map { it.name })
        shopping.delete(shopping.all().first().single().id)
        assertTrue(shopping.all().first().isEmpty())
    }

    @Test
    fun planKeepsOneEntryPerSlotAfterDeleteSlot() = runBlocking {
        plan.insert(PlanEntity(day = 1, slot = 0, mealId = "1", mealName = "Penne", thumb = "t", createdAt = 1))
        plan.insert(PlanEntity(day = 0, slot = 2, mealId = "2", mealName = "Soup", thumb = "t", createdAt = 2))
        assertEquals(listOf("Soup", "Penne"), plan.all().first().map { it.mealName })

        plan.deleteSlot(1, 0)
        plan.insert(PlanEntity(day = 1, slot = 0, mealId = "3", mealName = "Stew", thumb = "t", createdAt = 3))
        assertEquals(listOf("Soup", "Stew"), plan.all().first().map { it.mealName })

        plan.delete(plan.all().first().first().id)
        assertEquals(1, plan.all().first().size)
        plan.deleteAll()
        assertTrue(plan.all().first().isEmpty())
    }

    @Test
    fun cacheReplaceListIsTransactionalAndJoinsMeals() = runBlocking {
        cache.replaceList(
            "s:penne",
            listOf(
                CachedListItemEntity("s:penne", 0, "2", "Beta", "t"),
                CachedListItemEntity("s:penne", 1, "1", "Alpha", "t")
            ),
            listOf(cachedMeal("1", "Alpha"), cachedMeal("2", "Beta")),
            savedAt = 10
        )
        assertEquals(10L, cache.listStamp("s:penne"))
        assertEquals(listOf("Beta", "Alpha"), cache.listMeals("s:penne").map { it.name })

        cache.replaceList("s:penne", listOf(CachedListItemEntity("s:penne", 0, "1", "Alpha", "t")), emptyList(), 20)
        assertEquals(listOf("1"), cache.listItems("s:penne").map { it.mealId })
        assertEquals(20L, cache.listStamp("s:penne"))
    }

    @Test
    fun cacheSearchesByNameAndIngredientIgnoringCase() = runBlocking {
        cache.putMeals(listOf(cachedMeal("1", "Penne Arrabiata", ingredient = "Garlic"), cachedMeal("2", "Soup", ingredient = "water")))
        assertEquals(listOf("1"), cache.searchMeals("arrab").map { it.id })
        assertEquals(listOf("1"), cache.mealsWithIngredient("garlic").map { it.id })
        assertTrue(cache.searchMeals("pizza").isEmpty())
    }

    @Test
    fun cacheCategoriesKeepOrderAndMealOfDayIsPerDay() = runBlocking {
        cache.replaceCategories(
            listOf(
                com.example.recipebook.data.local.CachedCategoryEntity("2", "Pasta", "t", "d", 1),
                com.example.recipebook.data.local.CachedCategoryEntity("1", "Beef", "t", "d", 0)
            ),
            savedAt = 5
        )
        assertEquals(listOf("Beef", "Pasta"), cache.categories().map { it.name })
        assertEquals(5L, cache.listStamp("categories"))

        cache.saveMealOfDay("2026-12-09", cachedMeal("1", "Soup"))
        assertEquals("1", cache.pick("2026-12-09")!!.mealId)
        assertNull(cache.pick("2026-12-10"))
        assertEquals("2026-12-09", cache.lastPick()!!.day)
    }

    @Test
    fun cachePurgeDropsOldRowsButKeepsMealOfDay() = runBlocking {
        cache.replaceList("c:old", listOf(CachedListItemEntity("c:old", 0, "1", "A", "t")), listOf(cachedMeal("1", "A", savedAt = 1)), 1)
        cache.replaceList("c:new", listOf(CachedListItemEntity("c:new", 0, "2", "B", "t")), listOf(cachedMeal("2", "B", savedAt = 100)), 100)
        cache.saveMealOfDay("2026-12-09", cachedMeal("3", "Pick", savedAt = 1))

        cache.purge(before = 50)

        assertNull(cache.listStamp("c:old"))
        assertTrue(cache.listItems("c:old").isEmpty())
        assertEquals(100L, cache.listStamp("c:new"))
        assertNull(cache.meal("1"))
        assertNotNull(cache.meal("2"))
        assertNotNull(cache.meal("3"))
    }

    @Test
    fun cacheClearAllEmptiesEverythingButUserTables() = runBlocking {
        cache.replaceList("c:a", listOf(CachedListItemEntity("c:a", 0, "1", "A", "t")), listOf(cachedMeal("1", "A")), 1)
        cache.saveMealOfDay("2026-12-09", cachedMeal("2", "Pick"))
        favorites.insert(favorite("9", "Saved"))

        cache.clearAll()

        assertEquals(0, cache.mealCount().first())
        assertEquals(0, cache.listCount().first())
        assertNull(cache.lastSaved().first())
        assertNull(cache.lastPick())
        assertNotNull(favorites.get("9"))
    }
}
