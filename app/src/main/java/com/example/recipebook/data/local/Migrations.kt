// Room: миграция базы с версии 1 на версию 2 (кэш, покупки, план). Избранное и заметки сохраняются.

package com.example.recipebook.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `thumb` TEXT NOT NULL, `description` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_lists` (`listKey` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`listKey`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_list_items` (`listKey` TEXT NOT NULL, `position` INTEGER NOT NULL, `mealId` TEXT NOT NULL, `name` TEXT NOT NULL, `thumb` TEXT NOT NULL, PRIMARY KEY(`listKey`, `position`))"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cached_list_items_mealId` ON `cached_list_items` (`mealId`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cached_meals` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `area` TEXT NOT NULL, `instructions` TEXT NOT NULL, `thumb` TEXT NOT NULL, `tags` TEXT NOT NULL, `youtube` TEXT, `source` TEXT, `ingredients` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `daily_pick` (`day` TEXT NOT NULL, `mealId` TEXT NOT NULL, PRIMARY KEY(`day`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `shopping_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `measure` TEXT NOT NULL, `mealId` TEXT, `mealName` TEXT, `checked` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_shopping_items_checked` ON `shopping_items` (`checked`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `plan_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` INTEGER NOT NULL, `slot` INTEGER NOT NULL, `mealId` TEXT NOT NULL, `mealName` TEXT NOT NULL, `thumb` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_plan_entries_day_slot` ON `plan_entries` (`day`, `slot`)"
        )
    }
}
