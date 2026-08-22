package com.danitherev.lectoria.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.danitherev.lectoria.core.preferences.PageAnimation
import com.danitherev.lectoria.core.preferences.ReaderPreferences
import com.danitherev.lectoria.core.preferences.ReadingMode
import com.danitherev.lectoria.core.preferences.Theme
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * DataStore-backed implementation of [ReaderPreferencesRepository].
 *
 * Exactly four keys exist (rule R1); enum values are stored by name with a
 * safe fallback so a corrupted value never crashes preference loading.
 */
class DataStoreReaderPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : ReaderPreferencesRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val PAGE_ANIMATION = stringPreferencesKey("page_animation")
    }

    override val preferences: Flow<ReaderPreferences> =
        dataStore.data.map { prefs ->
            ReaderPreferences(
                theme = prefs[Keys.THEME]
                    ?.let { value -> Theme.entries.firstOrNull { it.name == value } }
                    ?: ReaderPreferences.DEFAULT_THEME,
                fontScale = prefs[Keys.FONT_SCALE] ?: ReaderPreferences.DEFAULT_FONT_SCALE,
                readingMode = prefs[Keys.READING_MODE]
                    ?.let { value -> ReadingMode.entries.firstOrNull { it.name == value } }
                    ?: ReaderPreferences.DEFAULT_READING_MODE,
                pageAnimation = prefs[Keys.PAGE_ANIMATION]
                    ?.let { value -> PageAnimation.entries.firstOrNull { it.name == value } }
                    ?: ReaderPreferences.DEFAULT_PAGE_ANIMATION,
            )
        }

    override suspend fun setTheme(theme: Theme) {
        dataStore.edit { prefs -> prefs[Keys.THEME] = theme.name }
    }

    override suspend fun setFontScale(scale: Float) {
        dataStore.edit { prefs -> prefs[Keys.FONT_SCALE] = scale }
    }

    override suspend fun setReadingMode(mode: ReadingMode) {
        dataStore.edit { prefs -> prefs[Keys.READING_MODE] = mode.name }
    }

    override suspend fun setPageAnimation(animation: PageAnimation) {
        dataStore.edit { prefs -> prefs[Keys.PAGE_ANIMATION] = animation.name }
    }
}
