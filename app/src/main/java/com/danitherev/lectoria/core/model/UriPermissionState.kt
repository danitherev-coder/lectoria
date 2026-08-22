package com.danitherev.lectoria.core.model

/**
 * State of the persisted SAF URI permission for a book.
 *
 * V0.3 (SAF import) will persist permissions and set GRANTED/NOT_GRANTED;
 * UNKNOWN means the state has not been established yet.
 */
enum class UriPermissionState {
    GRANTED,
    NOT_GRANTED,
    UNKNOWN,
}
