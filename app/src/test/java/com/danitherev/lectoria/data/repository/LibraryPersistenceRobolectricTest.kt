package com.danitherev.lectoria.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.danitherev.lectoria.core.database.AppDatabase
import com.danitherev.lectoria.core.database.ReadingProgressEntity
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Book-persistence scenarios 1–3 plus the cascade rule (spec delta),
 * executed on the JVM against an in-memory database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryPersistenceRobolectricTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomLibraryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomLibraryRepository(database.bookDao(), context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `inserted book is returned by id with every field`() = runTest {
        val book = Book(
            title = "El Tunel",
            uri = "content://media/external/file/7",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "el-tunel.epub",
            format = BookFormat.EPUB,
            author = "Ernesto Sabato",
            language = "es",
            addedAt = 1_700_000_000_000L,
        )

        val id = repository.addBook(book)
        val stored = repository.getBook(id)

        assertTrue(id > 0)
        assertNotNull(stored)
        assertEquals("El Tunel", stored!!.title)
        assertEquals(book.uri, stored.uri)
        assertEquals(book.fileName, stored.fileName)
        assertEquals(BookFormat.EPUB, stored.format)
        assertEquals(book.author, stored.author)
        assertEquals(book.language, stored.language)
        assertEquals(book.addedAt, stored.addedAt)
        assertFalse(stored.isFavorite)
    }

    @Test
    fun `observed library emits inserted books`() = runTest {
        repository.addBook(Book(title = "Ficciones"))
        repository.addBook(Book(title = "Rayuela"))

        val books = repository.observeBooks().first()

        assertEquals(2, books.size)
        assertEquals(setOf("Ficciones", "Rayuela"), books.map { it.title }.toSet())
    }

    @Test
    fun `favorite toggle persists across reread`() = runTest {
        val id = repository.addBook(Book(title = "Niebla"))
        assertFalse(repository.getBook(id)!!.isFavorite)

        repository.setFavorite(id, isFavorite = true)

        assertTrue(repository.getBook(id)!!.isFavorite)
    }

    @Test
    fun `deleting a book cascades to its progress`() = runTest {
        val id = repository.addBook(Book(title = "Rayuela"))
        database.readingProgressDao().upsert(
            ReadingProgressEntity(
                bookId = id,
                progression = 0.4,
                locatorJson = null,
                lastPage = null,
                lastChapter = "cap-4",
                updatedAt = 1L,
            ),
        )

        repository.deleteBook(id)

        assertNull(repository.getBook(id))
        assertNull(database.readingProgressDao().byBookId(id))
    }
}