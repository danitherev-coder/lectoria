package com.danitherev.lectoria.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Single Room database for Lectoria (schema v1, both entities atomically).
 *
 * Metadata only (rule R10). Schema export is disabled while there are no
 * migrations to manage.
 */
@Database(
    entities = [BookEntity::class, ReadingProgressEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun readingProgressDao(): ReadingProgressDao
}
