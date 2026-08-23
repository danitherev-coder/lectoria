package com.danitherev.lectoria.core.util

import android.content.ContentResolver
import android.net.Uri
import com.danitherev.lectoria.core.model.BookFormat

/**
 * Resolves a book's format from a SAF URI by querying the content resolver for
 * MIME type and falling back to extension sniffing.
 *
 * Pure function (no Android framework dependencies beyond ContentResolver for MIME
 * query), unit-testable with a mocked ContentResolver.
 */
object FormatResolver {

    private val MIME_TO_FORMAT = mapOf(
        "application/pdf" to BookFormat.PDF,
        "application/epub+zip" to BookFormat.EPUB,
        "text/plain" to BookFormat.TXT,
    )

    private val EXT_TO_FORMAT = mapOf(
        "epub" to BookFormat.EPUB,
        "pdf" to BookFormat.PDF,
        "txt" to BookFormat.TXT,
    )

    /**
     * Resolves the [BookFormat] for a given SAF URI.
     *
     * Resolution order:
     * 1. Query ContentResolver for MIME type; map known MIMEs to [BookFormat].
     * 2. If MIME is unknown or null, fall back to file extension from URI's
     *    last path segment (case-insensitive).
     * 3. If no extension or unknown extension, return [BookFormat.UNKNOWN].
     */
    fun resolve(contentResolver: ContentResolver, uri: Uri): BookFormat {
        val mime = contentResolver.getType(uri) ?: ""
        return MIME_TO_FORMAT[mime]
            ?: uri.lastPathSegment?.substringAfterLast('.')?.lowercase()?.let { EXT_TO_FORMAT[it] }
            ?: BookFormat.UNKNOWN
    }
}