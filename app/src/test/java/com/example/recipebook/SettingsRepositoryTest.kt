package com.example.recipebook

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.recipebook.data.model.RefreshResult
import com.example.recipebook.data.model.ThemeMode
import com.example.recipebook.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun repository() = SettingsRepository(
        PreferenceDataStoreFactory.create(scope = scope) { folder.newFile("settings.preferences_pb") }
    )

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun defaultsWhenNothingSaved() = runTest {
        val settings = repository().settings.first()
        assertTrue(settings.excludedCategories.isEmpty())
        assertTrue(settings.excludedIngredients.isEmpty())
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertFalse(settings.wifiOnly)
        assertEquals(1440, settings.refreshMinutes)
        assertEquals(0L, settings.lastRefreshAt)
    }

    @Test
    fun categoryToggleAddsAndRemoves() = runTest {
        val repository = repository()
        repository.toggleCategory("Pork")
        repository.toggleCategory("Seafood")
        assertEquals(setOf("Pork", "Seafood"), repository.settings.first().excludedCategories)
        repository.toggleCategory("Pork")
        assertEquals(setOf("Seafood"), repository.settings.first().excludedCategories)
    }

    @Test
    fun ingredientsAreTrimmedLowercasedAndBlankIgnored() = runTest {
        val repository = repository()
        repository.addIngredient("  Garlic ")
        repository.addIngredient("   ")
        repository.addIngredient("MILK")
        assertEquals(setOf("garlic", "milk"), repository.settings.first().excludedIngredients)
        repository.removeIngredient("garlic")
        assertEquals(setOf("milk"), repository.settings.first().excludedIngredients)
    }

    @Test
    fun themeWifiAndIntervalAreSaved() = runTest {
        val repository = repository()
        repository.setTheme(ThemeMode.DARK)
        repository.setWifiOnly(true)
        repository.setRefreshMinutes(360)
        val settings = repository.settings.first()
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertTrue(settings.wifiOnly)
        assertEquals(360, settings.refreshMinutes)
    }

    @Test
    fun refreshResultIsSaved() = runTest {
        val repository = repository()
        repository.saveRefresh(RefreshResult(checked = 5, changed = 2), at = 12345L)
        val settings = repository.settings.first()
        assertEquals(12345L, settings.lastRefreshAt)
        assertEquals(5, settings.lastRefreshChecked)
        assertEquals(2, settings.lastRefreshChanged)
    }
}
