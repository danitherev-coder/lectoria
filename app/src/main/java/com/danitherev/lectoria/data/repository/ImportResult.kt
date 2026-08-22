package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.model.Book

/**
 * Sealed result of a book import operation.
 *
 * All possible outcomes are explicit:
 * - [Success] with the imported [Book] (including assigned database id).
 * - [Duplicate] when the URI already exists in the library.
 * - [Error] with a reason string for any other failure.
 */
sealed interface ImportResult {
    data class Success(val book: Book) : ImportResult
    object Duplicate : ImportResult
    data class Error(val reason: String) : ImportResult
}