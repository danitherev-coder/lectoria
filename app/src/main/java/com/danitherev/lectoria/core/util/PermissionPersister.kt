package com.danitherev.lectoria.core.util

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import com.danitherev.lectoria.core.model.UriPermissionState

/**
 * Persists SAF URI permissions using ContentResolver.takePersistableUriPermission.
 *
 * Returns [UriPermissionState.GRANTED] on success, [UriPermissionState.NOT_GRANTED]
 * if a SecurityException is thrown (e.g., URI not persistable, permission revoked).
 */
object PermissionPersister {

    /**
     * Attempts to persist read permission for the given URI.
     *
     * @param contentResolver The content resolver to use for the permission request.
     * @param uri The SAF URI to persist permission for.
     * @return GRANTED if permission was persisted, NOT_GRANTED otherwise.
     */
    fun persist(contentResolver: ContentResolver, uri: Uri): UriPermissionState {
        return try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            UriPermissionState.GRANTED
        } catch (e: SecurityException) {
            UriPermissionState.NOT_GRANTED
        }
    }
}