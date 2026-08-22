package com.danitherev.lectoria.core.model

/**
 * A book entry in the user's library.
 *
 * V0.1 ships the minimal subset only (id + title). Fields such as author,
 * format, or file URI arrive with later versions.
 */
data class Book(
    val id: String,
    val title: String,
)
