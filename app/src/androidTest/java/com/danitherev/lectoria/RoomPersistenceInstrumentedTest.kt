package com.danitherev.lectoria

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.danitherev.lectoria.core.database.AppDatabase
import com.danitherev.lectoria.core.database.ReadingProgressEntity
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.ReadingProgress
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.RoomLibraryRepository
import com.danitherev.lectoria.data.repository.RoomReadingProgressRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented mirror of the JVM persistence scenarios (spec §14): book
 * insert/query/favorite plus progress save/recover/overwrite/cascade on a
 * real device or emulator. Run via: ./gradlew :app:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class RoomPersistenceInstrumentedTest {

    private lateinit var database: AppDatabase
    private lateinit var libraryRepository: RoomLibraryRepository
    private lateinit var progressRepository: RoomReadingProgressRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        libraryRepository = RoomLibraryRepository(database.bookDao(), context)
        progressRepository = RoomReadingProgressRepository(database.readingProgressDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertedBookIsReturnedById(): Unit = runBlocking {
        val id = libraryRepository.addBook(
            Book(
                title = "El Tunel",
                uri = "content://media/external/file/7",
                uriPermissionState = UriPermissionState.GRANTED,
                fileName = "el-tunel.epub",
                format = BookFormat.EPUB,
                author = "Ernesto Sabato",
            ),
        )

        val stored = libraryRepository.getBook(id)

        assertTrue(id > 0)
        assertNotNull(stored)
        assertEquals("El Tunel", stored!!.title)
        assertEquals(BookFormat.EPUB, stored.format)
        assertEquals("Ernesto Sabato", stored.author)
    }

    @Test
    fun observedLibraryEmitsInsertedBooks(): Unit = runBlocking {
        libraryRepository.addBook(Book(title = "Ficciones"))

        val books = libraryRepository.observeBooks().first()

        assertEquals(1, books.size)
        assertEquals("Ficciones", books.first().title)
    }

    @Test
    fun favoriteTogglePersists(): Unit = runBlocking {
        val id = libraryRepository.addBook(Book(title = "Niebla"))
        assertFalse(libraryRepository.getBook(id)!!.isFavorite)

        libraryRepository.setFavorite(id, isFavorite = true)

        assertTrue(libraryRepository.getBook(id)!!.isFavorite)
    }

    @Test
    fun progressRoundTripAndOverwrite(): Unit = runBlocking {
        val id = libraryRepository.addBook(Book(title = "Rayuela"))
        progressRepository.save(
            ReadingProgress(bookId = id, progression = 0.2, lastChapter = "cap-1"),
        )
        assertEquals(0.2, progressRepository.load(id)!!.progression, 0.0)

        progressRepository.save(ReadingProgress(bookId = id, progression = 0.6, lastPage = 42))

        val updated = progressRepository.load(id)
        assertEquals(0.6, updated!!.progression, 0.0)
        assertEquals(42, updated.lastPage)
        assertNull(updated.lastChapter)
    }

    @Test
    fun bookDeletionCascadesToProgress(): Unit = runBlocking {
        val id = libraryRepository.addBook(Book(title = "Rayuela"))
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

        libraryRepository.deleteBook(id)

        assertNull(libraryRepository.getBook(id))
        assertNull(database.readingProgressDao().byBookId(id))
    }
}
