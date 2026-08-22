package com.danitherev.lectoria.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Data access for persisted reading progress. Upsert semantics keep exactly
 * one row per book.
 */
@Dao
interface ReadingProgressDao {

    @Upsert
    suspend fun upsert(progress: ReadingProgressEntity)

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    suspend fun byBookId(bookId: Long): ReadingProgressEntity?

    @Query("SELECT * FROM reading_progress WHERE bookId = :bookId")
    fun observeForBook(bookId: Long): Flow<ReadingProgressEntity?>
}
