package com.danitherev.lectoria.feature.library

import androidx.lifecycle.ViewModel
import com.danitherev.lectoria.data.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for the Library screen, following unidirectional data flow:
 * the repository supplies data, the ViewModel exposes immutable state,
 * and the screen collects it.
 *
 * V0.1 has no repository I/O, so the state is built synchronously in the
 * constructor. The Hilt-scoped ViewModel survives configuration changes,
 * and state is restored without refetch.
 */
@HiltViewModel
class LibraryViewModel @Inject constructor(
    repository: LibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState(books = repository.getBooks()))

    /** Immutable state stream the Library screen collects. */
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()
}
