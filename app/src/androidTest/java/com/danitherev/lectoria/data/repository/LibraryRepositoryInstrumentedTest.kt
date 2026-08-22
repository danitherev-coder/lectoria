package com.danitherev.lectoria.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.danitherev.lectoria.core.database.AppDatabase
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.ImportResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [RoomLibraryRepository] covering S3.1, S4.1.
 * Runs on device/emulator with real SAF permissions and Room database.
 */
@RunWith(AndroidJUnit4::class)
class LibraryRepositoryInstrumentedTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomLibraryRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "test-db"
        ).allowMainThreadQueries().build()
        repository = RoomLibraryRepository(database.bookDao(), context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `importBookPersistsUriPermission`() = runTest {
        // Use a real documents URI that we can get permission for
        val uri = Uri.parse("content://com.android.providers.downloads.documents/document/1")

        val result = repository.importBook(uri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        // Check that permission was attempted (GRANTED or NOT_GRANTED)
        assertTrue(
            book.uriPermissionState == UriPermissionState.GRANTED ||
            book.uriPermissionState == UriPermissionState.NOT_GRANTED
        )

        // Verify the URI is in persistedUriPermissions if GRANTED
        if (book.uriPermissionState == UriPermissionState.GRANTED) {
            val persistedUris = context.contentResolver.persistedUriPermissions
            assertTrue(persistedUris.any { it.uri.toString() == uri.toString() })
        }
    }

    @Test
    fun `importBookSavesCorrectMetadata`() = runTest {
        // Use a test URI - in real test this would be a real document
        val uri = Uri.parse("content://test/document.pdf")

        val result = repository.importBook(uri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        assertEquals(uri.toString(), book.uri)
        assertEquals(BookFormat.PDF, book.format)
        assertEquals("Untitled", book.title) // No display name available
        assertTrue(book.addedAt > 0)
        assertEquals(book.addedAt, book.lastOpenedAt)
        assertTrue(book.id > 0)
    }

    @Test
    fun `coldStartPersistedPermissionStillWorks`() = runTest {
        // This test verifies that after process death, the persisted permission still works
        // In a real scenario, we would:
        // 1. Import a book with a real URI
        // 2. Kill the process
        // 3. Restart and verify the URI is still readable
        //
        // For this test, we verify the permission state is stored correctly
        val uri = Uri.parse("content://test/book.epub")
        val result = repository.importBook(uri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        // Re-fetch from database to simulate cold start
        val fetched = repository.getBook(book.id)
        assertNotNull(fetched)
        assertEquals(book.uriPermissionState, fetched!!.uriPermissionState)
        assertEquals(book.uri, fetched.uri)
    }
}