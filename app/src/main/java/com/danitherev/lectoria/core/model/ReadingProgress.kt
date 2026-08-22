package com.danitherev.lectoria.core.model

/**
 * A book's persisted reading position (spec §4.2, format-agnostic).
 *
 * `progression` is a 0.0–1.0 completion ratio; `locatorJson` carries the
 * exact position payload when the format provides one (Readium Locator for
 * EPUB from V0.5+). `lastPage` serves fixed-layout formats (PDF/CBZ).
 * `updatedAt` is epoch-millis UTC.
 */
data class ReadingProgress(
    val bookId: Long,
    val progression: Double = 0.0,
    val locatorJson: String? = null,
    val lastPage: Int? = null,
    val lastChapter: String? = null,
    val updatedAt: Long = 0L,
)
