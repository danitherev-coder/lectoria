package com.danitherev.lectoria.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.Room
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
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Instrumented tests for [RoomLibraryRepository] covering S3.1, S4.1.
 * Runs on device/emulator with real SAF permissions and Room database.
 * Uses FileProvider to expose test files as SAF URIs.
 */
@RunWith(AndroidJUnit4::class)
class LibraryRepositoryInstrumentedTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomLibraryRepository
    private lateinit var context: Context
    private lateinit var testPdfUri: Uri
    private lateinit var testEpubUri: Uri
    private lateinit var testTxtUri: Uri
    private lateinit var testPdfFile: File
    private lateinit var testEpubFile: File
    private lateinit var testTxtFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        // In-memory DB: each test instance starts isolated (persistent "test-db"
        // leaked rows across methods and turned repeated imports into duplicates).
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomLibraryRepository(database.bookDao(), context)

        // Create test files in app's internal files directory (exposed via FileProvider)
        val filesDir = context.filesDir
        testPdfFile = File(filesDir, "test.pdf").apply { writeText("dummy pdf content") }
        testEpubFile = File(filesDir, "test.epub").apply { writeText("dummy epub content") }
        testTxtFile = File(filesDir, "test.txt").apply { writeText("dummy txt content") }

        // Get content URIs via FileProvider
        val authority = "${context.packageName}.test.fileprovider"
        testPdfUri = FileProvider.getUriForFile(context, authority, testPdfFile)
        testEpubUri = FileProvider.getUriForFile(context, authority, testEpubFile)
        testTxtUri = FileProvider.getUriForFile(context, authority, testTxtFile)
    }

    @After
    fun tearDown() {
        database.close()
        testPdfFile.delete()
        testEpubFile.delete()
        testTxtFile.delete()
    }

    @Test
    fun `importBookWithFileProviderUriPersistsPermissionState`() {
        runTest {
        // FileProvider URIs will NOT grant persistable permissions (SecurityException)
        // PermissionPersister returns NOT_GRANTED - this is expected production behavior per R3
        val result = repository.importBook(testPdfUri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        // FileProvider URIs throw SecurityException on takePersistableUriPermission
        // PermissionPersister catches and returns NOT_GRANTED
        assertEquals(UriPermissionState.NOT_GRANTED, book.uriPermissionState)

        // Verify persistedUriPermissions does NOT contain the URI (since NOT_GRANTED)
        val persistedUris = context.contentResolver.persistedUriPermissions
        val hasPersisted = persistedUris.any { it.uri.toString() == testPdfUri.toString() }
        assertTrue("FileProvider URI should not be in persistedUriPermissions", !hasPersisted)
        }
    }

    @Test
    fun `importBookSavesCorrectMetadataWithFileProviderUri`() {
        runTest {
        val result = repository.importBook(testPdfUri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        assertEquals(testPdfUri.toString(), book.uri)
        // FormatResolver falls back to extension sniffing (.pdf -> PDF)
        assertEquals(BookFormat.PDF, book.format)
        // FileProvider displayName query may return file name
        assertNotNull(book.fileName)
        assertTrue(book.addedAt > 0)
        assertEquals(book.addedAt, book.lastOpenedAt)
        assertTrue(book.id > 0)
        }
    }

    @Test
    fun `importBookEpubViaExtensionSniffing`() {
        runTest {
        val result = repository.importBook(testEpubUri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        assertEquals(BookFormat.EPUB, book.format)
        assertEquals(testEpubUri.toString(), book.uri)
        }
    }

    @Test
    fun `importBookTxtViaExtensionSniffing`() {
        runTest {
        val result = repository.importBook(testTxtUri)

        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        assertEquals(BookFormat.TXT, book.format)
        assertEquals(testTxtUri.toString(), book.uri)
        }
    }

    @Test
    fun `coldStartReFetchesSameBook`() {
        runTest {
        val result = repository.importBook(testPdfUri)
        assertTrue(result is ImportResult.Success)
        val book = (result as ImportResult.Success).book

        // Re-fetch from database to simulate cold start
        val fetched = repository.getBook(book.id)
        assertNotNull(fetched)
        assertEquals(book.uriPermissionState, fetched!!.uriPermissionState)
        assertEquals(book.uri, fetched.uri)
        assertEquals(book.format, fetched.format)
        assertEquals(book.title, fetched.title)
        }
    }
}