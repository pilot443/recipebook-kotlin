package com.example.recipebook

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.recipebook.data.remote.toMeal
import com.example.recipebook.data.settings.SettingsRepository
import com.example.recipebook.ui.CookViewModel
import com.example.recipebook.ui.DetailViewModel
import com.example.recipebook.ui.FavoritesViewModel
import com.example.recipebook.ui.ListKind
import com.example.recipebook.ui.Load
import com.example.recipebook.ui.MealListViewModel
import com.example.recipebook.ui.MoreViewModel
import com.example.recipebook.ui.NotesViewModel
import com.example.recipebook.ui.PlannerViewModel
import com.example.recipebook.ui.RecipesViewModel
import com.example.recipebook.ui.ShoppingViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val env = TestEnv()
    private val api = env.api
    private val favorites = env.favorites
    private val repository = env.repository
    private lateinit var settings: SettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        settings = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("s.preferences_pb") }
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        scope.cancel()
    }

    private suspend fun <T> StateFlow<T>.await(predicate: (T) -> Boolean): T =
        withContext(Dispatchers.Default) { withTimeout(5000) { first(predicate) } }

    @Test
    fun recipesShowsCategoriesAndHidesExcluded() = runTest {
        val vm = RecipesViewModel(repository, settings)
        val all = vm.categories.await { it is Load.Ready } as Load.Ready
        assertEquals(listOf("Beef", "Pasta"), all.data.map { it.name })

        settings.toggleCategory("Pasta")
        val filtered = vm.categories.await { it is Load.Ready && it.data.size == 1 } as Load.Ready
        assertEquals(listOf("Beef"), filtered.data.map { it.name })
    }

    @Test
    fun recipesShowsNetworkErrorAndRecoversOnRetry() = runTest {
        api.failure = IOException("offline")
        val vm = RecipesViewModel(repository, settings)
        val failed = vm.categories.await { it is Load.Failed } as Load.Failed
        assertEquals(R.string.error_network, failed.message)

        api.failure = null
        vm.load()
        assertTrue(vm.categories.await { it is Load.Ready } is Load.Ready)
    }

    @Test
    fun searchListHidesMealsWithExcludedIngredient() = runTest {
        api.meals["1"] = mealJson("1", "Garlic pasta", ingredients = listOf("garlic" to "2"))
        api.meals["2"] = mealJson("2", "Plain pasta", ingredients = listOf("penne" to "200g"))
        settings.addIngredient("garlic")
        val vm = MealListViewModel(repository, settings, ListKind.SEARCH, "pasta")

        val ready = vm.content.await { it is Load.Ready && it.data.hidden == 1 } as Load.Ready
        assertEquals(listOf("Plain pasta"), ready.data.items.map { it.name })
    }

    @Test
    fun categoryListMarksSavedMeals() = runTest {
        repository.addFavorite(mealJson("10", "Lasagne").toMeal()!!)
        val vm = MealListViewModel(repository, settings, ListKind.CATEGORY, "Pasta")
        val ready = vm.content.await { it is Load.Ready } as Load.Ready
        assertEquals(1, ready.data.items.size)
        assertTrue(ready.data.items[0].saved)
    }

    @Test
    fun detailToggleFavoriteAddsAndRemoves() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        val vm = DetailViewModel(repository, settings, "1")
        vm.uiState.await { it.meal is Load.Ready }
        assertFalse(vm.uiState.value.favorite)

        vm.toggleFavorite()
        vm.uiState.await { it.favorite }
        assertEquals(1, favorites.rows.value.size)

        vm.toggleFavorite()
        vm.uiState.await { !it.favorite }
        assertTrue(favorites.rows.value.isEmpty())
    }

    @Test
    fun detailNotesCreateUpdateDeleteAndIgnoreBlank() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        val vm = DetailViewModel(repository, settings, "1")
        vm.uiState.await { it.meal is Load.Ready }

        vm.addNote("   ")
        vm.addNote("less salt")
        val created = vm.uiState.await { it.notes.size == 1 }.notes.single()
        assertEquals("less salt", created.text)

        vm.updateNote(created, "more garlic")
        assertEquals("more garlic", vm.uiState.await { it.notes.firstOrNull()?.text == "more garlic" }.notes.single().text)

        vm.updateNote(created, " ")
        vm.deleteNote(created)
        assertTrue(vm.uiState.await { it.notes.isEmpty() }.notes.isEmpty())
    }

    @Test
    fun detailWarnsAboutExcludedIngredient() = runTest {
        api.meals["1"] = mealJson("1", "Penne", ingredients = listOf("garlic" to "2"))
        settings.addIngredient("garlic")
        val vm = DetailViewModel(repository, settings, "1")
        val state = vm.uiState.await { it.conflicts.isNotEmpty() }
        assertEquals(listOf("garlic"), state.conflicts)
    }

    @Test
    fun detailShowsErrorWhenOfflineAndNotSaved() = runTest {
        api.failure = IOException("offline")
        val vm = DetailViewModel(repository, settings, "1")
        val state = vm.uiState.await { it.meal is Load.Failed }
        assertEquals(R.string.error_network, (state.meal as Load.Failed).message)
    }

    @Test
    fun favoritesSearchRemoveAndUndo() = runTest {
        repository.addFavorite(mealJson("1", "Penne").toMeal()!!)
        repository.addFavorite(mealJson("2", "Lasagne", category = "Beef").toMeal()!!)
        repository.addNote("1", "Penne", "note")
        val vm = FavoritesViewModel(repository, settings)

        val all = vm.items.await { it.size == 2 }
        assertEquals(1, all.first { it.meal.id == "1" }.notes)

        vm.onQueryChange("beef")
        assertEquals(listOf("Lasagne"), vm.items.await { it.size == 1 }.map { it.meal.name })

        vm.onQueryChange("")
        vm.items.await { it.size == 2 }
        vm.remove(all.first { it.meal.id == "1" }.meal)
        vm.items.await { it.size == 1 }
        vm.undoRemove()
        vm.items.await { it.size == 2 }
        assertEquals(setOf("1", "2"), favorites.rows.value.map { it.id }.toSet())
    }

    @Test
    fun notesScreenUpdatesAndDeletes() = runTest {
        repository.addNote("1", "Penne", "first")
        val vm = NotesViewModel(repository)
        val note = vm.notes.await { it.size == 1 }.single()

        vm.update(note, "edited")
        assertEquals("edited", vm.notes.await { it.firstOrNull()?.text == "edited" }.single().text)

        vm.delete(note)
        assertTrue(vm.notes.await { it.isEmpty() }.isEmpty())
    }

    @Test
    fun recipesShowsMealOfDayAndOfflineStamp() = runTest {
        api.randomMeal = mealJson("7", "Soup")
        val first = RecipesViewModel(repository, settings)
        val day = first.dayMeal.await { it is Load.Ready } as Load.Ready
        assertEquals("Soup", day.data.name)

        api.failure = IOException("offline")
        env.day = "2026-12-12"
        val offline = RecipesViewModel(repository, settings)
        val categories = offline.categories.await { it is Load.Ready } as Load.Ready
        assertEquals(1000L, categories.cachedAt)
        assertEquals(1000L, (offline.dayMeal.await { it is Load.Ready } as Load.Ready).cachedAt)
    }

    @Test
    fun listShowsSavedDataWithStampWhenOffline() = runTest {
        MealListViewModel(repository, settings, ListKind.CATEGORY, "Pasta").content.await { it is Load.Ready }
        api.failure = IOException("offline")
        val vm = MealListViewModel(repository, settings, ListKind.CATEGORY, "Pasta")
        val ready = vm.content.await { it is Load.Ready } as Load.Ready
        assertEquals(1000L, ready.cachedAt)
        assertEquals(1, ready.data.items.size)
    }

    @Test
    fun detailKeepsOpenedRecipeForOfflineUse() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        DetailViewModel(repository, settings, "1").uiState.await { it.meal is Load.Ready }
        api.failure = IOException("offline")
        val vm = DetailViewModel(repository, settings, "1")
        val state = vm.uiState.await { it.meal is Load.Ready }
        assertEquals(1000L, (state.meal as Load.Ready).cachedAt)
    }

    @Test
    fun detailAddsIngredientsToShoppingList() = runTest {
        api.meals["1"] = mealJson("1", "Penne", ingredients = listOf("penne" to "200g", "garlic" to "2"))
        val vm = DetailViewModel(repository, settings, "1")
        vm.uiState.await { it.meal is Load.Ready }

        vm.addOneToShopping("garlic", "2")
        withContext(Dispatchers.Default) { withTimeout(5000) { while (env.shopping.rows.value.isEmpty()) kotlinx.coroutines.yield() } }
        vm.addAllToShopping()
        withContext(Dispatchers.Default) { withTimeout(5000) { while (env.shopping.rows.value.size < 2) kotlinx.coroutines.yield() } }
        assertEquals(setOf("garlic", "penne"), env.shopping.rows.value.map { it.name }.toSet())
    }

    @Test
    fun shoppingScreenChecksEditsAndClears() = runTest {
        val vm = ShoppingViewModel(repository)
        vm.add("milk", "1 l")
        val item = vm.items.await { it.size == 1 }.single()

        vm.setChecked(item, true)
        assertTrue(vm.items.await { it.single().checked }.single().checked)

        vm.edit(item, "oat milk", "2 l")
        assertEquals("oat milk", vm.items.await { it.single().name == "oat milk" }.single().name)

        vm.clearBought()
        assertTrue(vm.items.await { it.isEmpty() }.isEmpty())

        vm.add("bread")
        vm.add("salt")
        vm.items.await { it.size == 2 }
        vm.delete(vm.items.value.first())
        vm.items.await { it.size == 1 }
        vm.clearAll()
        assertTrue(vm.items.await { it.isEmpty() }.isEmpty())
    }

    @Test
    fun plannerAddsRemovesAndSendsPlanToShopping() = runTest {
        api.meals["1"] = mealJson("1", "Penne", ingredients = listOf("penne" to "200g"))
        val meal = api.meals["1"]!!.toMeal()!!
        repository.addFavorite(meal)
        val vm = PlannerViewModel(repository)
        assertEquals(listOf("Penne"), vm.favorites.await { it.isNotEmpty() }.map { it.name })

        vm.add(0, 0, meal)
        val entry = vm.plan.await { it.size == 1 }.single()
        assertEquals("Penne", entry.mealName)

        vm.toShopping()
        withContext(Dispatchers.Default) { withTimeout(5000) { while (env.shopping.rows.value.isEmpty()) kotlinx.coroutines.yield() } }
        assertEquals(listOf("penne"), env.shopping.rows.value.map { it.name })

        vm.remove(entry.id)
        assertTrue(vm.plan.await { it.isEmpty() }.isEmpty())
        vm.add(1, 1, meal)
        vm.plan.await { it.size == 1 }
        vm.clear()
        assertTrue(vm.plan.await { it.isEmpty() }.isEmpty())
    }

    @Test
    fun moreScreenCountsNotesAndCache() = runTest {
        repository.addNote("1", "Penne", "a")
        repository.categories()
        val vm = MoreViewModel(repository)
        assertEquals(1, vm.notesCount.await { it == 1 })
        assertEquals(1, vm.cache.await { it.lists == 1 }.lists)
    }

    @Test
    fun cookScreenLoadsRecipeAndShowsOfflineError() = runTest {
        api.meals["1"] = mealJson("1", "Penne")
        val ready = CookViewModel(repository, "1").meal.await { it is Load.Ready } as Load.Ready
        assertEquals("Penne", ready.data.name)

        api.failure = IOException("offline")
        val failed = CookViewModel(repository, "9").meal.await { it is Load.Failed } as Load.Failed
        assertEquals(R.string.error_network, failed.message)
    }
}
