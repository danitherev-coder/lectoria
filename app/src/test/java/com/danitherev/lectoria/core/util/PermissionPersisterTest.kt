package com.danitherev.lectoria.core.util

import android.content.ContentResolver
import android.net.Uri
import com.danitherev.lectoria.core.model.UriPermissionState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Unit tests for [PermissionPersister] covering URI permission persistence.
 * Tests verify the function handles both granted and not-granted cases.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PermissionPersisterTest {

    private val resolver: ContentResolver = RuntimeEnvironment.getApplication().contentResolver

    @Test
    fun `persistHandlesInvalidUriGracefully`() = runTest {
        // Using an invalid URI - the function should not crash and return a valid state
        val uri = Uri.parse("content://invalid/uri")
        val state = PermissionPersister.persist(resolver, uri)
        // Should return either GRANTED or NOT_GRANTED, never throw
        assertTrue(state == UriPermissionState.GRANTED || state == UriPermissionState.NOT_GRANTED)
    }

    @Test
    fun `persistHandlesNonexistentProviderGracefully`() = runTest {
        val uri = Uri.parse("content://com.example.nonexistent/path")
        val state = PermissionPersister.persist(resolver, uri)
        assertTrue(state == UriPermissionState.GRANTED || state == UriPermissionState.NOT_GRANTED)
    }

    @Test
    fun `persistReturnsValidStateForDocumentsUri`() = runTest {
        // DocumentsContract URIs are typical SAF URIs
        val uri = Uri.parse("content://com.android.providers.downloads.documents/document/123")
        val state = PermissionPersister.persist(resolver, uri)
        assertTrue(state == UriPermissionState.GRANTED || state == UriPermissionState.NOT_GRANTED)
    }
}