package com.danitherev.lectoria.feature.library

import com.danitherev.lectoria.core.model.Book

/**
 * Immutable UI state for the Library screen.
 *
 * Single source of truth the screen renders; rebuilt whenever the
 * underlying data changes (V0.2 persistence will drive this).
 */
data class LibraryUiState(
    val books: List<Book> = emptyList(),
)
