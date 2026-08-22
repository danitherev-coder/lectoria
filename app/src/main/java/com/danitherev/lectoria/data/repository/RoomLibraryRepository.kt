package com.danitherev.lectoria.data.repository

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import androidx.annotation.NonNull
import com.danitherev.lectoria.core.database.BookDao
import com.danitherev.lectoria.core.model.Book
import com.danitherev.lectoria.core.model.BookFormat
import com.danitherev.lectoria.core.model.UriPermissionState
import com.danitherev.lectoria.core.util.FormatResolver
import com.danitherev.lectoria.core.util.PermissionPersister
import com.danitherev.lectoria.core.util.TitleDeriver
import com.danitherev.lectoria.data.repository.BookMapper.toDomain
import com.danitherev.lectoria.data.repository.BookMapper.toEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Room-backed implementation of [LibraryRepository].
 *
 * All rows leave the persistence layer through [BookMapper]; entities never
 * reach the feature layer.
 */
class RoomLibraryRepository @Inject constructor(
    private val bookDao: BookDao,
    @ApplicationContext private val context: Context,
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

    override suspend fun importBook(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        // 1. Dedup check
        val existing = bookDao.findByUri(uri.toString())
        if (existing != null) {
            ImportResult.Duplicate
        } else {
            // 2. Resolve format
            val format = resolveBookFormat(uri)

            // 3. Unsupported format check
            if (format == BookFormat.UNKNOWN) {
                ImportResult.Error("unsupported_format")
            } else {
                // 4. Persist URI permission
                val permissionState = persistUriPermission(uri)

                // 5. Fetch display name
                val fileName = fetchDisplayName(uri) ?: "Untitled"

                // 6. Derive title
                val title = deriveTitleFromFileName(fileName)

                // 7. Build Book domain model
                val now = System.currentTimeMillis()
                val book = Book(
                    title = title,
                    uri = uri.toString(),
                    uriPermissionState = permissionState,
                    fileName = fileName,
                    format = format,
                    addedAt = now,
                    lastOpenedAt = now,
                )

                // 8. Insert
                val id = bookDao.upsert(book.toEntity())
                ImportResult.Success(book.copy(id = id))
            }
        }
    }

    private fun resolveBookFormat(uri: Uri): BookFormat =
        FormatResolver.resolve(context.contentResolver, uri)

    private fun persistUriPermission(uri: Uri): UriPermissionState =
        PermissionPersister.persist(context.contentResolver, uri)

    private fun fetchDisplayName(uri: Uri): String? {
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val cursor = context.contentResolver.query(uri, projection, null, null, null)
        return cursor?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)
            } else {
                null
            }
        }
    }

    private fun deriveTitleFromFileName(fileName: String): String =
        TitleDeriver.derive(fileName)
}