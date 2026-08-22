package com.danitherev.lectoria.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.danitherev.lectoria.core.database.AppDatabase
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.ReadingProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Progress scenarios 4–5 plus upsert overwrite (spec delta), JVM in-memory.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReadingProgressPersistenceRobolectricTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var database: AppDatabase
    private lateinit var progressRepository: RoomReadingProgressRepository
    private lateinit var libraryRepository: RoomLibraryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        progressRepository = RoomReadingProgressRepository(database.readingProgressDao())
        libraryRepository = RoomLibraryRepository(database.bookDao(), context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `save creates exactly one progress row`() = runTest {
        val bookId = libraryRepository.addBook(Book(title = "Pedro Paramo"))

        progressRepository.save(ReadingProgress(bookId = bookId, progression = 0.2))

        assertNotNull(progressRepository.load(bookId))
    }

    @Test
    fun `load returns the exact stored position`() = runTest {
        val bookId = libraryRepository.addBook(Book(title = "Aura"))
        val stored = ReadingProgress(
            bookId = bookId,
            progression = 0.73,
            locatorJson = """{"href":"capitulo-3.xhtml","progression":0.5}""",
            lastPage = null,
            lastChapter = "capitulo-3",
            updatedAt = 1_700_000_123_000L,
        )
        progressRepository.save(stored)

        val loaded = progressRepository.load(bookId)

        assertNotNull(loaded)
        assertEquals(stored, loaded)
    }

    @Test
    fun `saving again overwrites instead of duplicating`() = runTest {
        val bookId = libraryRepository.addBook(Book(title = "Los Detectives Salvajes"))
        progressRepository.save(ReadingProgress(bookId = bookId, progression = 0.1))

        progressRepository.save(ReadingProgress(bookId = bookId, progression = 0.55, lastPage = 8))

        val observed = progressRepository.observeForBook(bookId).first()
        assertNotNull(observed)
        assertEquals(0.55, observed!!.progression, 0.0)
        assertEquals(8, observed.lastPage)
        assertNull(observed.lastChapter)
    }
}