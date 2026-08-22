package com.danitherev.lectoria.data.repository

import android.net.Uri
import com.danitherev.lectoria.core.model.Book
import kotlinx.coroutines.flow.Flow

/**
 * Access to the user's library of books.
 *
 * Room is the source of truth from V0.2: reads are observed as a Flow and
 * writes suspend. Repositories are the only storage gate (rule R15).
 */
interface LibraryRepository {

    /** All books, sorted by insertion id; emits on every change. */
    fun observeBooks(): Flow<List<Book>>

    suspend fun getBook(id: Long): Book?

    /** Persists a new book; returns the assigned database id. */
    suspend fun addBook(book: Book): Long

    suspend fun setFavorite(bookId: Long, isFavorite: Boolean)

    /** Removes a book (and its progress via cascade). Never deletes files. */
    suspend fun deleteBook(bookId: Long)

    /** Imports a book from a SAF URI. Handles permission, format, dedup. */
    suspend fun importBook(uri: Uri): ImportResult
}
