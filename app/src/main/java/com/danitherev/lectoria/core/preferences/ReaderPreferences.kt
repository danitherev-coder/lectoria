package com.danitherev.lectoria.core.preferences

/**
 * Reader preferences (spec §V0.2). Exactly four fields — the count guard in
 * the Robolectric suite enforces this (rule R1: no speculative prefs).
 *
 * Preferences persist via DataStore and are exposed as a Flow; applying
 * them to reader or theme UI belongs to later versions.
 */
data class ReaderPreferences(
    val theme: Theme = DEFAULT_THEME,
    val fontScale: Float = DEFAULT_FONT_SCALE,
    val readingMode: ReadingMode = DEFAULT_READING_MODE,
    val pageAnimation: PageAnimation = DEFAULT_PAGE_ANIMATION,
) {

    companion object {
        val DEFAULT_THEME = Theme.SYSTEM
        const val DEFAULT_FONT_SCALE = 1.0f
        val DEFAULT_READING_MODE = ReadingMode.PAGED
        val DEFAULT_PAGE_ANIMATION = PageAnimation.SLIDE
    }
}

/** Application theme basis before V0.2 epics apply it. */
enum class Theme { SYSTEM, LIGHT, DARK }

/** How the reader renders content once engines land. */
enum class ReadingMode { PAGED, SCROLL }

/** Page-turn animation once reader UX arrives. */
enum class PageAnimation { SLIDE, FADE, NONE }
