package com.danitherev.lectoria.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Persisted reading position for one book (spec §4.2, format-agnostic).
 *
 * Cascade delete keeps a deleted book from leaving orphaned progress rows.
 */
@Entity(
    tableName = "reading_progress",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ReadingProgressEntity(
    @PrimaryKey
    val bookId: Long,
    val progression: Double,
    val locatorJson: String?,
    val lastPage: Int?,
    val lastChapter: String?,
    val updatedAt: Long,
)
