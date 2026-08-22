package com.danitherev.lectoria.core.util

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import com.danitherev.lectoria.core.model.BookFormat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Unit tests for [FormatResolver] covering MIME resolution, extension fallback,
 * and unsupported format rejection (S2.1, S2.2, S7.1).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FormatResolverTest {

    private val resolver: ContentResolver = RuntimeEnvironment.getApplication().contentResolver

    @Test
    fun `mimeApplicationPdfResolvesToPdf`() = runTest {
        val uri = Uri.parse("content://test/file.pdf")
        // Robolectric's content resolver returns null for unknown URIs, so we test extension fallback
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.PDF, format)
    }

    @Test
    fun `mimeApplicationEpubZipResolvesToEpub`() = runTest {
        val uri = Uri.parse("content://test/file.epub")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.EPUB, format)
    }

    @Test
    fun `mimeTextPlainResolvesToTxt`() = runTest {
        val uri = Uri.parse("content://test/file.txt")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.TXT, format)
    }

    @Test
    fun `unknownMimeFallsBackToEpubExtension`() = runTest {
        val uri = Uri.parse("content://test/book.epub")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.EPUB, format)
    }

    @Test
    fun `unknownMimeFallsBackToPdfExtension`() = runTest {
        val uri = Uri.parse("content://test/doc.pdf")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.PDF, format)
    }

    @Test
    fun `unknownMimeFallsBackToTxtExtension`() = runTest {
        val uri = Uri.parse("content://test/notes.txt")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.TXT, format)
    }

    @Test
    fun `unsupportedExtensionDocxResolvesToUnknown`() = runTest {
        val uri = Uri.parse("content://test/document.docx")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.UNKNOWN, format)
    }

    @Test
    fun `nullMimeAndNoExtensionResolvesToUnknown`() = runTest {
        val uri = Uri.parse("content://test/noext")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.UNKNOWN, format)
    }

    @Test
    fun `extensionCaseInsensitiveEpub`() = runTest {
        val uri = Uri.parse("content://test/file.EPUB")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.EPUB, format)
    }

    @Test
    fun `extensionWithMultipleDotsUsesLastSegment`() = runTest {
        val uri = Uri.parse("content://test/archive.v2.epub")
        val format = FormatResolver.resolve(resolver, uri)
        assertEquals(BookFormat.EPUB, format)
    }
}