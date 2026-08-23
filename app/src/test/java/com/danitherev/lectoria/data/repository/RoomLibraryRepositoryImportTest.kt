package com.danitherev.lectoria.data.repository

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.danitherev.lectoria.core.database.AppDatabase
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.ImportResult.Duplicate
import com.danitherev.lectoria.data.repository.ImportResult.Error
import com.danitherev.lectoria.data.repository.ImportResult.Success
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Tests for [RoomLibraryRepository.importBook] covering S4.1, S5.1, S6.1, S7.1.
 * Uses Robolectric for Room and ContentResolver.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomLibraryRepositoryImportTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomLibraryRepository
    private lateinit var realContext: Context
    private lateinit var realContentResolver: ContentResolver

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()

        realContext = RuntimeEnvironment.getApplication()
        realContentResolver = realContext.contentResolver

        repository = RoomLibraryRepository(database.bookDao(), realContext)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `importBookSucceedsForNewUriWithPdfFormat`() = runTest {
        val uri = Uri.parse("content://test/book.pdf")
        // Robolectric returns null for unknown URIs, so format resolution falls back to extension

        val result = repository.importBook(uri)

        assertTrue(result is Success)
        val book = (result as Success).book
        assertEquals("content://test/book.pdf", book.uri)
        assertEquals(BookFormat.PDF, book.format)
        assertEquals("Untitled", book.title) // query returns null -> fileName = "Untitled"
        assertTrue(book.id > 0)
        assertEquals(book.addedAt, book.lastOpenedAt)
        assertTrue(book.addedAt > 0)
    }

    @Test
    fun `importBookSucceedsForNewUriWithEpubFormatViaExtensionFallback`() = runTest {
        val uri = Uri.parse("content://test/book.epub")

        val result = repository.importBook(uri)

        assertTrue(result is Success)
        val book = (result as Success).book
        assertEquals(BookFormat.EPUB, book.format)
    }

    @Test
    fun `importBookSucceedsForNewUriWithTxtFormat`() = runTest {
        val uri = Uri.parse("content://test/notes.txt")

        val result = repository.importBook(uri)

        assertTrue(result is Success)
        val book = (result as Success).book
        assertEquals(BookFormat.TXT, book.format)
    }

    @Test
    fun `importBookReturnsDuplicateForExistingUri`() = runTest {
        val uri = Uri.parse("content://test/existing.epub")

        // First import
        val result1 = repository.importBook(uri)
        assertTrue(result1 is Success)

        // Second import of same URI
        val result2 = repository.importBook(uri)

        assertEquals(Duplicate, result2)
    }

    @Test
    fun `importBookReturnsErrorForUnsupportedFormat`() = runTest {
        val uri = Uri.parse("content://test/document.docx")

        val result = repository.importBook(uri)

        assertTrue(result is Error)
        val error = result as Error
        assertEquals("unsupported_format", error.reason)
    }

    @Test
    fun `importBookSetsPermissionStateBasedOnPersistResult`() = runTest {
        val uri = Uri.parse("content://test/granted.pdf")

        val result = repository.importBook(uri)

        assertTrue(result is Success)
        val book = (result as Success).book
        // With Robolectric's mock ContentResolver, takePersistableUriPermission doesn't throw
        // so permission state will be GRANTED
        assertEquals(UriPermissionState.GRANTED, book.uriPermissionState)
    }
}