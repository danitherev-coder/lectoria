package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.model.Book

/**
 * Access to the user's library of books.
 *
 * V0.1 has no I/O: implementations return the list synchronously and the
 * ViewModel wraps it into a StateFlow.
 */
interface LibraryRepository {
    fun getBooks(): List<Book>
}
