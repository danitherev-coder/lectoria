package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.database.BookEntity
import com.danitherev.lectoria.core.database.ReadingProgressEntity
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.ReadingProgress
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.BookMapper.toDomain
import com.danitherev.lectoria.data.repository.BookMapper.toEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Mapper contract: lossless round trips, default construction, and safe
 * fallbacks for corrupted enum strings (no exceptions from bad rows).
 */
class BookMapperTest {

    @Test
    fun `book maps to entity and back without loss`() {
        val book = Book(
            title = "Storia de lectoria",
            id = 7L,
            uri = "content://media/external/file/42",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "historia.epub",
            format = BookFormat.EPUB,
            author = "Anonimo",
            publisher = "Editorial",
            language = "es",
            coverUri = "content://media/external/file/43",
            addedAt = 1_700_000_000_000L,
            lastOpenedAt = 1_700_000_500_000L,
            isFavorite = true,
            isFinished = false,
        )

        assertEquals(book, book.toEntity().toDomain())
    }

    @Test
    fun `book defaults fill every unmapped field`() {
        val book = Book(title = "Solo titulo")

        assertEquals(0L, book.id)
        assertEquals("", book.uri)
        assertEquals(UriPermissionState.UNKNOWN, book.uriPermissionState)
        assertEquals(BookFormat.UNKNOWN, book.format)
        assertEquals(false, book.isFavorite)
        assertEquals(false, book.isFinished)
    }

    @Test
    fun `unknown enum strings fall back instead of throwing`() {
        val entity = BookEntity(
            id = 1L,
            uri = "",
            uriPermissionState = "GARBAGE",
            fileName = "",
            format = "GARBAGE",
            title = "T",
            author = "",
            publisher = "",
            language = "",
            coverUri = "",
            addedAt = 0L,
            lastOpenedAt = 0L,
            isFavorite = false,
            isFinished = false,
        )

        val domain = entity.toDomain()

        assertEquals(BookFormat.UNKNOWN, domain.format)
        assertEquals(UriPermissionState.UNKNOWN, domain.uriPermissionState)
    }

    @Test
    fun `reading progress maps to entity and back without loss`() {
        val progress = ReadingProgress(
            bookId = 3L,
            progression = 0.35,
            locatorJson = """{"href":"chapter-2.xhtml"}""",
            lastPage = null,
            lastChapter = "capitulo-2",
            updatedAt = 1_700_000_000_000L,
        )

        assertEquals(progress, progress.toEntity().toDomain())
    }

    @Test
    fun `reading progress entity round trip preserves nullable page`() {
        val entity = ReadingProgressEntity(
            bookId = 4L,
            progression = 0.5,
            locatorJson = null,
            lastPage = 142,
            lastChapter = null,
            updatedAt = 1L,
        )

        val domain = entity.toDomain()

        assertEquals(142, domain.lastPage)
        assertEquals(null, domain.locatorJson)
        assertEquals(entity, domain.toEntity())
    }
}
