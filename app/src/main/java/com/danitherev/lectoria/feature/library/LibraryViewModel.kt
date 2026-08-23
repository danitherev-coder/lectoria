package com.danitherev.lectoria.feature.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danitherev.lectoria.data.repository.ImportResult
import com.danitherev.lectoria.data.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the Library screen, following unidirectional data flow:
 * the repository supplies data as a Flow, the ViewModel exposes immutable
 * state, and the screen collects it.
 *
 * Books are observed from Room; the state survives configuration changes
 * via the Hilt-scoped ViewModel without refetching.
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: LibraryRepository,
) : ViewModel() {

    /** Immutable state stream the Library screen collects. */
    val uiState: StateFlow<LibraryUiState> = repository.observeBooks()
        .map { books -> LibraryUiState(books = books) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LibraryUiState(),
        )

    /** One-shot import result for Snackbar feedback (conflated broadcast). */
    private val _importResult = Channel<ImportResult>(Channel.CONFLATED)

    /** Pure one-shot Flow: each event is consumed exactly once by a single collector.
     * Does NOT cache or replay values; re-subscription after navigation does not re-emit old results.
     * Iterator-based flow; hasNext() throws CancellationException when coroutine is cancelled.
     */
    val importResult: Flow<ImportResult> = kotlinx.coroutines.flow.flow {
        val iterator = _importResult.iterator()
        while (iterator.hasNext()) emit(iterator.next())
    }

    /** Called when user taps the FAB; picker is launched from Screen. */
    fun onAddBookClicked() {
        // No-op: picker launched from LibraryScreen via rememberLauncherForActivityResult
    }

    /** Handles the picker result from the Screen. Silent abort on null (cancel). */
    suspend fun handlePickerResult(uri: Uri?) {
        if (uri != null) {
            val result = repository.importBook(uri)
            _importResult.trySend(result)
        }
        // null uri (cancel) → silent abort per R6
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}