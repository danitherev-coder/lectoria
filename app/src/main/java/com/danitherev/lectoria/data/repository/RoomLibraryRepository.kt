package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.database.BookDao
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.data.repository.BookMapper.toDomain
import com.danitherev.lectoria.data.repository.BookMapper.toEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [LibraryRepository].
 *
 * All rows leave the persistence layer through [BookMapper]; entities never
 * reach the feature layer.
 */
class RoomLibraryRepository @Inject constructor(
    private val bookDao: BookDao,
) : LibraryRepository {

    override fun observeBooks(): Flow<List<Book>> =
        bookDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getBook(id: Long): Book? = bookDao.byId(id)?.toDomain()

    override suspend fun addBook(book: Book): Long = bookDao.upsert(book.toEntity())

    override suspend fun setFavorite(bookId: Long, isFavorite: Boolean) {
        bookDao.setFavorite(bookId, isFavorite)
    }

    override suspend fun deleteBook(bookId: Long) {
        bookDao.deleteById(bookId)
    }
}
