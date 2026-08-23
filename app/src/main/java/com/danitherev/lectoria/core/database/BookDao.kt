package com.danitherev.lectoria.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Data access for persisted books.
 *
 * @Upsert returns the inserted row id, or -1 when an existing row is updated.
 */
@Dao
interface BookDao {

    @Upsert
    suspend fun upsert(book: BookEntity): Long

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun byId(id: Long): BookEntity?

    @Query("SELECT * FROM books ORDER BY id ASC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("UPDATE books SET isFavorite = :isFavorite WHERE id = :bookId")
    suspend fun setFavorite(bookId: Long, isFavorite: Boolean)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM books WHERE uri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): BookEntity?
}
