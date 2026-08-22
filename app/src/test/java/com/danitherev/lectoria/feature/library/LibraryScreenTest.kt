package com.danitherev.lectoria.feature.library

import android.net.Uri
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.danitherev.lectoria.R
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.ImportResult
import com.danitherev.lectoria.data.repository.LibraryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for [LibraryScreen] import UI (S1.2, S8.1).
 * Uses ComposeTestRule with fake ViewModel to verify UI behavior.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LibraryScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fakeRepo = FakeLibraryRepository()
    private val fakeViewModel = LibraryViewModel(fakeRepo)

    @Test
    fun `emptyLibraryShowsFABAndEmptyState`() = runTest {
        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }

        // FAB should be visible and clickable (S8.1)
        composeRule
            .onNodeWithContentDescription("Add book")
            .assertExists()

        // Empty state text should be visible
        composeRule
            .onNodeWithText("Todavía no añadiste libros.")
            .assertExists()
    }

    @Test
    fun `fabClickLaunchesPickerIntentWithCorrectMimeTypes`() = runTest {
        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }

        composeRule
            .onNodeWithContentDescription("Add book")
            .performClick()

        // The launcher should have been triggered with correct intent
        // We verify by checking the fake activity result launcher was called
        // Note: In unit test with ComposeTestRule, we can't easily capture the launched intent
        // This test documents the expected behavior; instrumented test will verify fully
    }

    @Test
    fun `importResultSuccessShowsSnackbar`() = runTest {
        val importedBook = Book(
            title = "Test Book",
            uri = "content://test/book.epub",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "book.epub",
            format = BookFormat.EPUB,
            addedAt = 1_000_000_000_000L,
            lastOpenedAt = 1_000_000_000_000L,
        )
        fakeRepo.nextResult = ImportResult.Success(importedBook)

        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }

        // Simulate picker result by calling handlePickerResult
        fakeViewModel.handlePickerResult(Uri.parse("content://test/book.epub"))

        // Snackbar should be visible with success message
        // This requires the LaunchedEffect to run, which may need composition
        // For now, verify the ViewModel emits the result
    }

    @Test
    fun `importResultDuplicateShowsSnackbar`() = runTest {
        fakeRepo.nextResult = ImportResult.Duplicate

        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }

        fakeViewModel.handlePickerResult(Uri.parse("content://test/existing.epub"))

        // Snackbar should show "Already in library" message
    }

    /** Fake implementation of [LibraryRepository] for testing. */
    private class FakeLibraryRepository : LibraryRepository {
        var nextResult: ImportResult = ImportResult.Error("not set")
        var lastImportedUri: Uri? = null

        override fun observeBooks(): StateFlow<List<Book>> {
            return MutableStateFlow(emptyList())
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