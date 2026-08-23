package com.danitherev.lectoria.feature.library

import android.net.Uri
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.ImportResult
import com.danitherev.lectoria.data.repository.LibraryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for [LibraryViewModel] import functionality (S5.1, S6.1, S9.2, S10.1).
 * Uses a fake repository to verify ViewModel behavior in isolation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryViewModelImportTest {

    private val fakeRepo = FakeLibraryRepository()
    private lateinit var viewModel: LibraryViewModel

    @Test
    fun `handlePickerResultCallsRepoImportBookAndEmitsSuccess`() = runTest {
        val uri = Uri.parse("content://test/book.epub")
        val importedBook = Book(
            title = "Test Book",
            uri = uri.toString(),
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "book.epub",
            format = BookFormat.EPUB,
            addedAt = 1_000_000_000_000L,
            lastOpenedAt = 1_000_000_000_000L,
        )
        fakeRepo.nextResult = ImportResult.Success(importedBook)

        viewModel = LibraryViewModel(fakeRepo)

        // Collect the importResult flow to trigger emission
        var capturedResult: ImportResult? = null
        val job = launch {
            viewModel.importResult.collect { result ->
                capturedResult = result
            }
        }

        viewModel.handlePickerResult(uri)
        advanceUntilIdle()
        job.cancel()

        assertEquals(uri, fakeRepo.lastImportedUri)
        assertNotNull(capturedResult)
        assertTrue(capturedResult is ImportResult.Success)
        assertEquals(importedBook, (capturedResult as ImportResult.Success).book)
    }

    @Test
    fun `handlePickerResultEmitsDuplicateWhenRepoReturnsDuplicate`() = runTest {
        val uri = Uri.parse("content://test/existing.epub")
        fakeRepo.nextResult = ImportResult.Duplicate

        viewModel = LibraryViewModel(fakeRepo)

        var capturedResult: ImportResult? = null
        val job = launch {
            viewModel.importResult.collect { result ->
                capturedResult = result
            }
        }

        viewModel.handlePickerResult(uri)
        advanceUntilIdle()
        job.cancel()

        assertNotNull(capturedResult)
        assertSame(ImportResult.Duplicate, capturedResult)
    }

    @Test
    fun `handlePickerResultEmitsErrorWhenRepoReturnsError`() = runTest {
        val uri = Uri.parse("content://test/document.docx")
        fakeRepo.nextResult = ImportResult.Error("unsupported_format")

        viewModel = LibraryViewModel(fakeRepo)

        var capturedResult: ImportResult? = null
        val job = launch {
            viewModel.importResult.collect { result ->
                capturedResult = result
            }
        }

        viewModel.handlePickerResult(uri)
        advanceUntilIdle()
        job.cancel()

        assertNotNull(capturedResult)
        assertTrue(capturedResult is ImportResult.Error)
        assertEquals("unsupported_format", (capturedResult as ImportResult.Error).reason)
    }

    @Test
    fun `handlePickerResultWithNullUriDoesNothing`() = runTest {
        viewModel = LibraryViewModel(fakeRepo)

        var capturedResult: ImportResult? = null
        val job = launch {
            viewModel.importResult.collect { result ->
                capturedResult = result
            }
        }

        viewModel.handlePickerResult(null)
        advanceUntilIdle()
        job.cancel()

        assertNull(capturedResult) // No emission for null URI (silent abort per R6)
    }

    @Test
    fun `replayGuardAfterDuplicateDoesNotReemit`() = runTest {
        val uri = Uri.parse("content://test/replay.epub")
        fakeRepo.nextResult = ImportResult.Duplicate

        viewModel = LibraryViewModel(fakeRepo)

        // First: consume the duplicate emission
        var firstResult: ImportResult? = null
        var job = launch {
            viewModel.importResult.collect { result ->
                firstResult = result
            }
        }
        viewModel.handlePickerResult(uri)
        advanceUntilIdle()
        job.cancel()

        assertSame(ImportResult.Duplicate, firstResult)

        // Second: start a new collector AFTER the event was already sent
        // Since the Flow is a cold receiveAsFlow from a CONFLATED channel,
        // new collectors should NOT receive the old value (channel has no buffer for replay)
        var secondResult: ImportResult? = null
        job = launch {
            viewModel.importResult.collect { result ->
                secondResult = result
            }
        }
        // Wait a bit to ensure no emission arrives
        advanceUntilIdle()
        job.cancel()

        assertNull(secondResult) // No replay after re-subscription
    }

    @Test
    fun `onAddBookClickedDoesNothingPickerLaunchedFromScreen`() = runTest {
        viewModel = LibraryViewModel(fakeRepo)
        viewModel.onAddBookClicked()

        // No repo call expected; picker is launched from Screen
        // This test documents the design decision
    }

    /** Fake implementation of [LibraryRepository] for testing. */
    private class FakeLibraryRepository : LibraryRepository {
        var nextResult: ImportResult = ImportResult.Error("not set")
        var lastImportedUri: Uri? = null

        override fun observeBooks(): Flow<List<Book>> {
            return kotlinx.coroutines.flow.MutableStateFlow(emptyList())
        }

        override suspend fun getBook(id: Long): Book? = null

        override suspend fun addBook(book: Book): Long = 0L

        override suspend fun setFavorite(bookId: Long, isFavorite: Boolean) {}

        override suspend fun deleteBook(bookId: Long) {}

        override suspend fun importBook(uri: Uri): ImportResult {
            lastImportedUri = uri
            return nextResult
        }
    }
}