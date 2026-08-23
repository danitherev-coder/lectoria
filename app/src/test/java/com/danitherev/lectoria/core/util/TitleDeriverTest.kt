package com.danitherev.lectoria.core.util

import com.danitherev.lectoria.core.model.BookFormat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [TitleDeriver] covering title derivation from fileName
 * (S4.2).
 */
class TitleDeriverTest {

    @Test
    fun `deriveStripsExtension`() = runTest {
        val title = TitleDeriver.derive("book.epub")
        assertEquals("book", title)
    }

    @Test
    fun `deriveStripsPdfExtension`() = runTest {
        val title = TitleDeriver.derive("document.pdf")
        assertEquals("document", title)
    }

    @Test
    fun `deriveStripsTxtExtension`() = runTest {
        val title = TitleDeriver.derive("notes.txt")
        assertEquals("notes", title)
    }

    @Test
    fun `deriveHandlesMultipleDots`() = runTest {
        val title = TitleDeriver.derive("archive.v2.epub")
        assertEquals("archive.v2", title)
    }

    @Test
    fun `deriveReturnsUntitledForNull`() = runTest {
        val title = TitleDeriver.derive("")
        assertEquals("Untitled", title)
    }

    @Test
    fun `deriveReturnsUntitledForBlank`() = runTest {
        val title = TitleDeriver.derive("   ")
        assertEquals("Untitled", title)
    }

    @Test
    fun `deriveReturnsUntitledForHyphen`() = runTest {
        val title = TitleDeriver.derive("-")
        assertEquals("Untitled", title)
    }

    @Test
    fun `deriveTrimsWhitespace`() = runTest {
        val title = TitleDeriver.derive("  my book.epub  ")
        assertEquals("my book", title)
    }

    @Test
    fun `deriveHandlesNoExtension`() = runTest {
        val title = TitleDeriver.derive("README")
        assertEquals("README", title)
    }
}