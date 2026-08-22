package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.database.BookEntity
import com.danitherev.lectoria.core.database.ReadingProgressEntity
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.ReadingProgress
import com.danitherev.lectoria.core.model.UriPermissionState

/**
 * Explicit domain <-> entity conversion. Enum strings found no match fall
 * back to a UNKNOWN state instead of throwing, so a corrupted row never
 * crashes the library (spec §15 error handling intent).
 */
internal object BookMapper {

    fun Book.toEntity(): BookEntity = BookEntity(
        id = id,
        uri = uri,
        uriPermissionState = uriPermissionState.name,
        fileName = fileName,
        format = format.name,
        title = title,
        author = author,
        publisher = publisher,
        language = language,
        coverUri = coverUri,
        addedAt = addedAt,
        lastOpenedAt = lastOpenedAt,
        isFavorite = isFavorite,
        isFinished = isFinished,
    )

    fun BookEntity.toDomain(): Book = Book(
        id = id,
        uri = uri,
        uriPermissionState = UriPermissionState.entries.firstOrNull { it.name == uriPermissionState }
            ?: UriPermissionState.UNKNOWN,
        fileName = fileName,
        format = BookFormat.entries.firstOrNull { it.name == format } ?: BookFormat.UNKNOWN,
        title = title,
        author = author,
        publisher = publisher,
        language = language,
        coverUri = coverUri,
        addedAt = addedAt,
        lastOpenedAt = lastOpenedAt,
        isFavorite = isFavorite,
        isFinished = isFinished,
    )

    fun ReadingProgress.toEntity(): ReadingProgressEntity = ReadingProgressEntity(
        bookId = bookId,
        progression = progression,
        locatorJson = locatorJson,
        lastPage = lastPage,
        lastChapter = lastChapter,
        updatedAt = updatedAt,
    )

    fun ReadingProgressEntity.toDomain(): ReadingProgress = ReadingProgress(
        bookId = bookId,
        progression = progression,
        locatorJson = locatorJson,
        lastPage = lastPage,
        lastChapter = lastChapter,
        updatedAt = updatedAt,
    )
}
