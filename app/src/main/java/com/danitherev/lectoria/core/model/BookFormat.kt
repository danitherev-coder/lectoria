package com.danitherev.lectoria.core.model

/**
 * Publication formats Lectoria recognizes.
 *
 * EPUB 2 and EPUB 3 share a single format marker; the reader engine (V0.5+)
 * differentiates them at open time. IMAGE covers JPG/JPEG/PNG/WEBP (V0.13+).
 * UNKNOWN is the default until an import flow (V0.3+) detects the real format.
 */
enum class BookFormat {
    EPUB,
    PDF,
    TXT,
    CBZ,
    IMAGE,
    UNKNOWN,
}
