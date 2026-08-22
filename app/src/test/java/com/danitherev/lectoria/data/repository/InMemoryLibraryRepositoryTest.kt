package com.danitherev.lectoria.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the V0.1 in-memory repository.
 *
 * Precondition under test: V0.1 ships no seeded data and no I/O, so the
 * repository deterministically returns an empty list (spec: deterministic
 * empty content drives the Library state).
 */
class InMemoryLibraryRepositoryTest {

    @Test
    fun getBooks_returnsEmptyList() {
        val repository: LibraryRepository = InMemoryLibraryRepository()

        val books = repository.getBooks()

        assertTrue("Expected no books in the V0.1 in-memory repository", books.isEmpty())
    }

    @Test
    fun getBooks_isDeterministic_acrossCalls() {
        val repository: LibraryRepository = InMemoryLibraryRepository()

        val firstCall = repository.getBooks()
        val secondCall = repository.getBooks()

        assertEquals("getBooks() must return the same content on every call", firstCall, secondCall)
        assertTrue("Expected the deterministic library to stay empty", secondCall.isEmpty())
    }
}
