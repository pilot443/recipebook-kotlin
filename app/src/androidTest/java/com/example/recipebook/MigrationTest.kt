package com.example.recipebook

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.recipebook.data.local.AppDatabase
import com.example.recipebook.data.local.MIGRATION_1_2
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrationFrom1To2KeepsFavoritesAndNotesAndAddsNewTables() {
        helper.createDatabase("migration.db", 1).apply {
            execSQL(
                "INSERT INTO favorites(id, name, category, area, instructions, thumb, tags, youtube, source, " +
                    "ingredients, addedAt, checkedAt) VALUES('1', 'Penne', 'Pasta', 'Italian', 'x', 't', 'a,b', " +
                    "NULL, NULL, '[]', 1, 1)"
            )
            execSQL(
                "INSERT INTO notes(mealId, mealName, text, createdAt, updatedAt) VALUES('1', 'Penne', 'n', 1, 1)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate("migration.db", 2, true, MIGRATION_1_2)

        db.query("SELECT COUNT(*) FROM favorites").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM notes").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
        db.execSQL(
            "INSERT INTO shopping_items(name, measure, mealId, mealName, checked, createdAt) " +
                "VALUES('milk', '', NULL, NULL, 0, 1)"
        )
        db.query("SELECT COUNT(*) FROM shopping_items").use {
            it.moveToFirst()
            assertEquals(1, it.getInt(0))
        }
    }
}
