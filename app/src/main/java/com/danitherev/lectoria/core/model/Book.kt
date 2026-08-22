package com.danitherev.lectoria.core.model

/**
 * A book entry in the user's library (spec §4.1 full field set).
 *
 * Metadata only — the publication content itself never enters the database
 * (spec rule R10); the original file stays where the user placed it.
 * Timestamps are epoch-millis UTC. `id` is 0 until Room assigns the key.
 */
data class Book(
    val title: String,
    val id: Long = 0L,
    val uri: String = "",
    val uriPermissionState: UriPermissionState = UriPermissionState.UNKNOWN,
    val fileName: String = "",
    val format: BookFormat = BookFormat.UNKNOWN,
    val author: String = "",
    val publisher: String = "",
    val language: String = "",
    val coverUri: String = "",
    val addedAt: Long = 0L,
    val lastOpenedAt: Long = 0L,
    val isFavorite: Boolean = false,
    val isFinished: Boolean = false,
)
