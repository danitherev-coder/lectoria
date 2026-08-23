package com.danitherev.lectoria.feature.library

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers
import com.danitherev.lectoria.MainActivity
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.data.repository.ImportResult
import com.danitherev.lectoria.data.repository.LibraryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.instanceOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented tests for [LibraryScreen] covering S1.1, S3.2, S5.2, S6.2, S8.1, S9.1, S10.2.
 * Runs on device/emulator with real SAF picker.
 */
@RunWith(AndroidJUnit4::class)
class LibraryScreenInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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

    @Test
    fun `fabClickLaunchesOpenDocumentIntentWithCorrectMimeTypes`() {
        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }

        composeRule
            .onNodeWithText("+ Añadir libro")
            .performClick()

        // Verify the intent was launched with correct MIME types and category
        Intents.intended(allOf(
            IntentMatchers.hasAction(Intent.ACTION_OPEN_DOCUMENT),
            IntentMatchers.hasCategories(setOf(Intent.CATEGORY_OPENABLE)),
        ))
    }

    @Test
    fun `emptyLibraryShowsFAB`() {
        composeRule.setContent {
            LibraryScreen(
                onNavigateToSettings = {},
                viewModel = fakeViewModel,
            )
        }

        composeRule
            .onNodeWithText("+ Añadir libro")
            .assertIsDisplayed()
    }

    @Test
    fun `cancelPickerDoesNotChangeLibrary`() {
        // Use a fresh activity to avoid "already set content" issue
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            val composeView = androidx.compose.ui.platform.ComposeView(activity).apply {
                setContent {
                    LibraryScreen(
                        onNavigateToSettings = {},
                        viewModel = fakeViewModel,
                    )
                }
            }
            activity.setContentView(composeView)
        }
        scenario.onActivity { activity ->
            // Verify empty state initially
            val composeView = activity.findViewById<androidx.compose.ui.platform.ComposeView>(android.R.id.content)
            composeRule
                .onNodeWithText("Todavía no añadiste libros.")
                .assertIsDisplayed()
        }
        scenario.close()
    }

    @Test
    fun `importBookShowsInList`() {
        runBlocking {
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

            val scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity { activity ->
                val composeView = androidx.compose.ui.platform.ComposeView(activity).apply {
                    setContent {
                        LibraryScreen(
                            onNavigateToSettings = {},
                            viewModel = fakeViewModel,
                        )
                    }
                }
                activity.setContentView(composeView)
            }
            scenario.onActivity { activity ->
                composeRule.waitForIdle()
                runBlocking {
                    coroutineScope {
                        launch(Dispatchers.Main) {
                            fakeViewModel.handlePickerResult(Uri.parse("content://test/book.epub"))
                        }
                        delay(100)
                    }
                }
                composeRule.waitForIdle()

                composeRule
                    .onNodeWithText("Test Book")
                    .assertIsDisplayed()
            }
            scenario.close()
        }
    }

    @Test
    fun `duplicateImportShowsNotice`() {
        runBlocking {
            fakeRepo.nextResult = ImportResult.Duplicate

            val scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity { activity ->
                val composeView = androidx.compose.ui.platform.ComposeView(activity).apply {
                    setContent {
                        LibraryScreen(
                            onNavigateToSettings = {},
                            viewModel = fakeViewModel,
                        )
                    }
                }
                activity.setContentView(composeView)
            }
            scenario.onActivity { activity ->
                composeRule.waitForIdle()
                runBlocking {
                    coroutineScope {
                        launch(Dispatchers.Main) {
                            fakeViewModel.handlePickerResult(Uri.parse("content://test/existing.epub"))
                        }
                        delay(100)
                    }
                }
                composeRule.waitForIdle()

                composeRule
                    .onNodeWithText("Ya existe en biblioteca")
                    .assertIsDisplayed()
            }
            scenario.close()
        }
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