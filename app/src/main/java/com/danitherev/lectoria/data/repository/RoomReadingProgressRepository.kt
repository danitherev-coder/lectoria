package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.database.ReadingProgressDao
import com.danitherev.lectoria.core.model.ReadingProgress
import com.danitherev.lectoria.data.repository.BookMapper.toDomain
import com.danitherev.lectoria.data.repository.BookMapper.toEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [ReadingProgressRepository]. Rows leave the
 * persistence layer through [BookMapper]; entities never reach features.
 */
class RoomReadingProgressRepository @Inject constructor(
    private val dao: ReadingProgressDao,
) : ReadingProgressRepository {

    override fun observeForBook(bookId: Long): Flow<ReadingProgress?> =
        dao.observeForBook(bookId).map { entity -> entity?.toDomain() }

    override suspend fun load(bookId: Long): ReadingProgress? =
        dao.byBookId(bookId)?.toDomain()

    override suspend fun save(progress: ReadingProgress) {
        dao.upsert(progress.toEntity())
    }
}
