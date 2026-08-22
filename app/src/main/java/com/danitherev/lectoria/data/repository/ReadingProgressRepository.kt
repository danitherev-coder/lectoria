package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.model.ReadingProgress
import kotlinx.coroutines.flow.Flow

/**
 * Storage gate for reading positions (rule R15).
 *
 * Format-agnostic: each engine stores whatever position payload it needs
 * (Readium Locator JSON for EPUB from V0.5+, page numbers for PDF/CBZ).
 */
interface ReadingProgressRepository {

    /** Progress for one book, or null when the book has none; emits on change. */
    fun observeForBook(bookId: Long): Flow<ReadingProgress?>

    suspend fun load(bookId: Long): ReadingProgress?

    /** Saves with upsert semantics; saving again overwrites, never duplicates. */
    suspend fun save(progress: ReadingProgress)
}
