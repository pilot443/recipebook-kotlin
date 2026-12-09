package com.example.recipebook

import com.example.recipebook.data.model.AppSettings
import com.example.recipebook.data.model.Ingredient
import com.example.recipebook.data.model.Meal
import com.example.recipebook.data.model.conflicts
import com.example.recipebook.data.remote.toMeal
import com.example.recipebook.ui.categoryLabel
import com.example.recipebook.ui.instructionSteps
import com.example.recipebook.ui.secureUrl
import com.example.recipebook.ui.videoUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MapperAndHelpersTest {

    @Test
    fun mapperCollectsIngredientsFromFlatFields() {
        val meal = mealJson("1", "Penne", ingredients = listOf("penne" to "200g", "garlic" to "2 cloves")).toMeal()
        assertNotNull(meal)
        assertEquals(listOf(Ingredient("penne", "200g"), Ingredient("garlic", "2 cloves")), meal!!.ingredients)
    }

    @Test
    fun mapperSkipsEmptyIngredientsAndTrimsMeasure() {
        val meal = mealJson("1", "Penne", ingredients = listOf("penne" to " 200g ")).toMeal()!!
        assertEquals(1, meal.ingredients.size)
        assertEquals("200g", meal.ingredients[0].measure)
    }

    @Test
    fun mapperReadsTagsAndNullableLinks() {
        val meal = mealJson("1", "Penne", youtube = null).toMeal()!!
        assertEquals(listOf("Pasta", "Quick"), meal.tags)
        assertNull(meal.youtube)
        assertNull(meal.source)
    }

    @Test
    fun mapperReturnsNullWithoutId() {
        val broken = kotlinx.serialization.json.JsonObject(mapOf("strMeal" to kotlinx.serialization.json.JsonPrimitive("x")))
        assertNull(broken.toMeal())
    }

    @Test
    fun instructionStepsDropStepHeadingsAndBlankLines() {
        val steps = instructionSteps("STEP 1\nBoil water.\n\nstep 2\nAdd pasta.\n")
        assertEquals(listOf("Boil water.", "Add pasta."), steps)
    }

    @Test
    fun videoUrlTurnsWatchLinkIntoMobilePage() {
        assertEquals(
            "https://m.youtube.com/watch?v=abc123",
            videoUrl("https://www.youtube.com/watch?v=abc123")
        )
        assertEquals("https://example.com/x", videoUrl("https://example.com/x"))
    }

    @Test
    fun secureUrlUpgradesHttpOnly() {
        assertEquals("https://example.com/a", secureUrl("http://example.com/a"))
        assertEquals("https://example.com/a", secureUrl("https://example.com/a"))
    }

    @Test
    fun categoryLabelKnownAndUnknown() {
        assertEquals("Паста", categoryLabel("Pasta"))
        assertEquals("Unknown", categoryLabel("Unknown"))
    }

    @Test
    fun conflictsFindExcludedCategoryAndIngredient() {
        val meal = Meal(
            "1", "Penne", "Pasta", "Italian", "", "", emptyList(), null, null,
            listOf(Ingredient("Garlic Clove", "1"), Ingredient("penne", "200g"))
        )
        val settings = AppSettings(
            excludedCategories = setOf("pasta"),
            excludedIngredients = setOf("garlic", "milk")
        )
        assertEquals(listOf("Pasta", "garlic"), settings.conflicts(meal))
        assertEquals(emptyList<String>(), AppSettings().conflicts(meal))
    }
}
