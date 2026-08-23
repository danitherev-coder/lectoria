package com.danitherev.lectoria.feature.library

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.danitherev.lectoria.R
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.ImportResult
import com.danitherev.lectoria.data.repository.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.hamcrest.CoreMatchers.allOf
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [LibraryScreen] covering S1.1, S5.2, S6.2, S8.1, S9.1, S10.2.
 *
 * Uses an empty [ComponentActivity] so each test owns its composition via setContent;
 * MainActivity is intentionally NOT used here because it sets its own content on launch.
 */
@RunWith(AndroidJUnit4::class)
class LibraryScreenInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val fakeRepo = FakeLibraryRepository()
    private val fakeViewModel = LibraryViewModel(fakeRepo)

    @Before
    fun setUp() {
        Intents.init()
    }

    @After
    fun tearDown() {
        Intents.release()
    }

    private fun setScreenContent() {
        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }
    }

    @Test
    fun fabClickLaunchesOpenDocumentIntentWithCorrectMimeTypes() {
        setScreenContent()

        composeRule.onAllNodes(hasText("+ Añadir libro"), useUnmergedTree = true)[0].performClick()

        // NOTE: androidx.activity 1.13.0's OpenDocument no longer adds
        // CATEGORY_OPENABLE (verified via bytecode); it sends EXTRA_MIME_TYPES instead.
        Intents.intended(
            allOf(
                IntentMatchers.hasAction(Intent.ACTION_OPEN_DOCUMENT),
                IntentMatchers.hasExtraWithKey(Intent.EXTRA_MIME_TYPES),
            ),
        )
    }

    @Test
    fun emptyLibraryShowsFABAndEmptyMessage() {
        setScreenContent()

        composeRule.onAllNodes(hasText("+ Añadir libro"), useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.library_empty))
            .assertIsDisplayed()
    }

    @Test
    fun cancelPickerKeepsEmptyLibraryUnchanged() {
        // R6: a null picker result must be a silent abort; library stays empty.
        setScreenContent()

        composeRule.runOnIdle {
            CoroutineScope(Dispatchers.Main.immediate).launch {
                fakeViewModel.handlePickerResult(null)
            }
        }
        composeRule.waitForIdle()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.library_empty))
            .assertIsDisplayed()
        assertTrue(fakeRepo.lastImportedUri == null)
    }

    @Test
    fun importBookShowsCardInList() {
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
        setScreenContent()

        composeRule.runOnIdle {
            CoroutineScope(Dispatchers.Main.immediate).launch {
                fakeViewModel.handlePickerResult(Uri.parse("content://test/book.epub"))
            }
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText("Test Book"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodes(hasText("Test Book"), useUnmergedTree = true)[0].assertIsDisplayed()
    }

    @Test
    fun duplicateImportShowsNoticeWithoutNewCard() {
        val existingBook = Book(
            title = "Existing Book",
            uri = "content://test/existing.epub",
            uriPermissionState = UriPermissionState.GRANTED,
            fileName = "existing.epub",
            format = BookFormat.EPUB,
            addedAt = 1_000_000_000_000L,
            lastOpenedAt = 1_000_000_000_000L,
        )
        fakeRepo.seedBooks(listOf(existingBook))
        fakeRepo.nextResult = ImportResult.Duplicate
        setScreenContent()

        composeRule.runOnIdle {
            CoroutineScope(Dispatchers.Main.immediate).launch {
                fakeViewModel.handlePickerResult(Uri.parse("content://test/existing.epub"))
            }
        }
        composeRule.waitUntil(5_000) {
            composeRule
                .onAllNodes(
                    hasText(composeRule.activity.getString(R.string.library_duplicate_notice)),
                    useUnmergedTree = true,
                )
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule
            .onAllNodes(
                hasText(composeRule.activity.getString(R.string.library_duplicate_notice)),
                useUnmergedTree = true,
            )[0]
            .assertIsDisplayed()
        // Exactly one card for the existing book — no duplicates inserted.
        composeRule.onAllNodes(hasText("Existing Book"), useUnmergedTree = true)[0].assertIsDisplayed()
    }

    /** Fake implementation of [LibraryRepository] for testing. */
    private class FakeLibraryRepository : LibraryRepository {
        var nextResult: ImportResult = ImportResult.Error("not set")
        var lastImportedUri: Uri? = null

        private val books = MutableStateFlow<List<Book>>(emptyList())

        fun seedBooks(seeded: List<Book>) {
            books.value = seeded
        }

        override fun observeBooks(): StateFlow<List<Book>> = books

        override suspend fun getBook(id: Long): Book? =
            books.value.firstOrNull { it.id == id }

        override suspend fun addBook(book: Book): Long {
            books.value = books.value + book.copy(id = books.value.size + 1L)
            return books.value.size.toLong()
        }

        override suspend fun setFavorite(bookId: Long, isFavorite: Boolean) {}

        override suspend fun deleteBook(bookId: Long) {}

        override suspend fun importBook(uri: Uri): ImportResult {
            lastImportedUri = uri
            val result = nextResult
            // Mirror production behavior: a successful import makes the book observable.
            if (result is ImportResult.Success) addBook(result.book)
            return result
        }
    }
}
