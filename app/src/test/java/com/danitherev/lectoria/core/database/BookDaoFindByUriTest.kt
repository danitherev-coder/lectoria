package com.danitherev.lectoria.core.database

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.BookMapper.toEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests for [BookDao.findByUri] deduplication query.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BookDaoFindByUriTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var database: AppDatabase
    private lateinit var bookDao: BookDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        bookDao = database.bookDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `findByUriReturnsEntityWhenExists`() = runTest {
        val book = Book(
            title = "Test Book",
            uri = "content://test/book.epub",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "book.epub",
            format = BookFormat.EPUB,
            addedAt = 1_000_000_000_000L,
            lastOpenedAt = 1_000_000_000_000L,
        )
        val id = bookDao.upsert(book.toEntity())
        assertTrue(id > 0)

        val found = bookDao.findByUri("content://test/book.epub")

        assertNotNull(found)
        assertEquals("content://test/book.epub", found!!.uri)
    }

    @Test
    fun `findByUriReturnsNullWhenNotExists`() = runTest {
        val found = bookDao.findByUri("content://test/nonexistent.epub")
        assertNull(found)
    }

    @Test
    fun `findByUriReturnsFirstMatchWhenMultiple`() = runTest {
        val book1 = Book(
            title = "Book 1",
            uri = "content://test/duplicate.epub",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "book1.epub",
            format = BookFormat.EPUB,
            addedAt = 1_000_000_000_000L,
            lastOpenedAt = 1_000_000_000_000L,
        )
        val book2 = Book(
            title = "Book 2",
            uri = "content://test/duplicate.epub",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "book2.epub",
            format = BookFormat.EPUB,
            addedAt = 2_000_000_000_000L,
            lastOpenedAt = 2_000_000_000_000L,
        )
        bookDao.upsert(book1.toEntity())
        bookDao.upsert(book2.toEntity())

        val found = bookDao.findByUri("content://test/duplicate.epub")

        assertNotNull(found)
        // Should return one of them (LIMIT 1)
        assertEquals("content://test/duplicate.epub", found!!.uri)
    }

    @Test
    fun `findByUriCaseSensitiveMatch`() = runTest {
        val book = Book(
            title = "Test",
            uri = "content://test/Book.EPUB",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "Book.EPUB",
            format = BookFormat.EPUB,
            addedAt = 1_000_000_000_000L,
            lastOpenedAt = 1_000_000_000_000L,
        )
        bookDao.upsert(book.toEntity())

        // Exact case match
        val foundExact = bookDao.findByUri("content://test/Book.EPUB")
        assertNotNull(foundExact)

        // Different case should not match (SQLite default is case-sensitive for non-ASCII)
        val foundDifferentCase = bookDao.findByUri("content://test/book.epub")
        assertNull(foundDifferentCase)
    }
}