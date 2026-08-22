package com.danitherev.lectoria.data.repository

import com.danitherev.lectoria.core.preferences.ReaderPreferences
import com.danitherev.lectoria.core.preferences.PageAnimation
import com.danitherev.lectoria.core.preferences.ReadingMode
import com.danitherev.lectoria.core.preferences.Theme
import kotlinx.coroutines.flow.Flow

/**
 * Storage gate for reader preferences (rule R15).
 *
 * Emits defaults before any write and reflects every setter update. No UI
 * observation exists yet — applying prefs lands in later versions.
 */
interface ReaderPreferencesRepository {

    val preferences: Flow<ReaderPreferences>

    suspend fun setTheme(theme: Theme)

    suspend fun setFontScale(scale: Float)

    suspend fun setReadingMode(mode: ReadingMode)

    suspend fun setPageAnimation(animation: PageAnimation)
}
