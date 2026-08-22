package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.model.Book
import javax.inject.Inject

/**
 * In-memory implementation of [LibraryRepository].
 *
 * V0.1 ships no seeded data and no persistence, so the library is
 * deterministically empty. The DAO/persistence implementation arrives in V0.2.
 */
class InMemoryLibraryRepository @Inject constructor() : LibraryRepository {

    override fun getBooks(): List<Book> = emptyList()
}
