package com.example.recipebook

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.work.WorkInfo
import com.example.recipebook.data.model.ThemeMode
import com.example.recipebook.data.settings.SettingsRepository
import com.example.recipebook.ui.SettingsViewModel
import com.example.recipebook.work.RefreshScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

private data class Scheduled(val minutes: Int, val wifiOnly: Boolean, val replace: Boolean)

private class FakeScheduler : RefreshScheduler {
    val calls = mutableListOf<Scheduled>()
    var nowCalls = 0
    val state = MutableStateFlow<WorkInfo.State?>(null)
    val periodic = MutableStateFlow<WorkInfo?>(null)

    override fun schedulePeriodic(minutes: Int, wifiOnly: Boolean, replace: Boolean) {
        calls += Scheduled(minutes, wifiOnly, replace)
    }

    override fun refreshNow() {
        nowCalls++
        state.value = WorkInfo.State.ENQUEUED
    }

    override fun nowState(): Flow<WorkInfo.State?> = state

    override fun periodicInfo(): Flow<WorkInfo?> = periodic
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val scheduler = FakeScheduler()
    private val env = TestEnv()
    private lateinit var store: SettingsRepository
    private lateinit var vm: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        store = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("s.preferences_pb") }
        )
        vm = SettingsViewModel(store, scheduler, env.repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        scope.cancel()
    }

    private suspend fun <T> StateFlow<T>.await(predicate: (T) -> Boolean): T =
        withContext(Dispatchers.Default) { withTimeout(5000) { first(predicate) } }

    @Test
    fun settingsAreExposedAndChangeThroughViewModel() = runTest {
        vm.settings.await { it.themeMode == ThemeMode.SYSTEM }
        vm.setTheme(ThemeMode.DARK)
        vm.toggleCategory("Pork")
        vm.addIngredient("Garlic")
        val settings = vm.settings.await {
            it.themeMode == ThemeMode.DARK && it.excludedCategories == setOf("Pork") &&
                it.excludedIngredients == setOf("garlic")
        }
        assertTrue(settings.excludedCategories.contains("Pork"))

        vm.removeIngredient("garlic")
        assertTrue(vm.settings.await { it.excludedIngredients.isEmpty() }.excludedIngredients.isEmpty())
    }

    @Test
    fun wifiOnlyReschedulesPeriodicWorkWithNewConstraints() = runTest {
        vm.setWifiOnly(true)
        vm.settings.await { it.wifiOnly }
        withContext(Dispatchers.Default) { withTimeout(5000) { while (scheduler.calls.isEmpty()) kotlinx.coroutines.yield() } }
        assertEquals(Scheduled(1440, true, true), scheduler.calls.last())
    }

    @Test
    fun intervalChangeReschedulesPeriodicWork() = runTest {
        vm.setRefreshMinutes(15)
        withContext(Dispatchers.Default) { withTimeout(5000) { while (scheduler.calls.isEmpty()) kotlinx.coroutines.yield() } }
        assertEquals(Scheduled(15, false, true), scheduler.calls.last())
        assertEquals(15, store.settings.first().refreshMinutes)
    }

    @Test
    fun refreshNowStartsWorkAndExposesState() = runTest {
        vm.refreshState.await { it == null }
        vm.refreshNow()
        assertEquals(1, scheduler.nowCalls)
        assertEquals(WorkInfo.State.ENQUEUED, vm.refreshState.await { it != null })
    }

    @Test
    fun matteGlassIsSavedInDataStore() = runTest {
        assertFalse(vm.settings.await { true }.matteGlass)
        vm.setMatteGlass(true)
        assertTrue(vm.settings.await { it.matteGlass }.matteGlass)
        assertTrue(store.settings.first().matteGlass)
    }

    @Test
    fun clearCacheEmptiesSavedDataAndKeepsUserData() = runTest {
        env.api.meals["1"] = mealJson("1", "Penne")
        env.repository.search("penne")
        env.repository.addNote("1", "Penne", "keep")
        assertEquals(1, vm.cache.await { it.meals == 1 }.meals)

        vm.clearCache()
        assertEquals(0, vm.cache.await { it.meals == 0 }.lists)
        assertEquals(1, env.notes.rows.value.size)
    }

    @Test
    fun periodicWorkInfoIsExposed() = runTest {
        vm.periodic.await { it == null }
        assertEquals(null, vm.periodic.value)
    }
}
