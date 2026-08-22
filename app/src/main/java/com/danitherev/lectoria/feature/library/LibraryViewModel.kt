package com.danitherev.lectoria.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.danitherev.lectoria.data.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    repository: LibraryRepository,
) : ViewModel() {

    /** Immutable state stream the Library screen collects. */
    val uiState: StateFlow<LibraryUiState> = repository.observeBooks()
        .map { books -> LibraryUiState(books = books) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LibraryUiState(),
        )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
