package com.example.recipebook

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.recipebook.data.RecipeRepository
import com.example.recipebook.data.remote.toMeal
import com.example.recipebook.data.settings.SettingsRepository
import com.example.recipebook.ui.DetailViewModel
import com.example.recipebook.ui.FavoritesViewModel
import com.example.recipebook.ui.ListKind
import com.example.recipebook.ui.Load
import com.example.recipebook.ui.MealListViewModel
import com.example.recipebook.ui.NotesViewModel
import com.example.recipebook.ui.RecipesViewModel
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
    private val api = FakeApi()
    private val favorites = FakeFavoriteDao()
    private val notes = FakeNoteDao()
    private val repository = RecipeRepository(api, favorites, notes) { 1000L }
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
}
