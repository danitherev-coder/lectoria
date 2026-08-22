package com.danitherev.lectoria.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persisted book metadata (spec §4.1). Content is never stored (rule R10).
 *
 * Enums and URIs are stored as plain strings with explicit mapper conversion
 * (no TypeConverters); timestamps are epoch-millis UTC.
 */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val uri: String,
    val uriPermissionState: String,
    val fileName: String,
    val format: String,
    val title: String,
    val author: String,
    val publisher: String,
    val language: String,
    val coverUri: String,
    val addedAt: Long,
    val lastOpenedAt: Long,
    val isFavorite: Boolean,
    val isFinished: Boolean,
)
