package com.danitherev.lectoria.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.danitherev.lectoria.core.preferences.PageAnimation
import com.danitherev.lectoria.core.preferences.ReaderPreferences
import com.danitherev.lectoria.core.preferences.ReadingMode
import com.danitherev.lectoria.core.preferences.Theme
import java.io.File
import java.lang.reflect.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Preference scenario 6 plus defaults, update flow, and the four-field
 * guard (spec delta). Each DataStore gets an isolated temp file and its own
 * dedicated scope; restarting the store over the same file simulates an
 * app restart.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderPreferencesRobolectricTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun freshFile(name: String): File =
        File(context.cacheDir, "$name.preferences_pb").apply { delete() }

    private fun dedicatedScope(): CoroutineScope =
        CoroutineScope(Dispatchers.IO + SupervisorJob())

    private fun repository(file: File, scope: CoroutineScope): ReaderPreferencesRepository {
        val dataStore: DataStore<Preferences> =
            PreferenceDataStoreFactory.create(scope = scope) { file }
        return DataStoreReaderPreferencesRepository(dataStore)
    }

    @Test
    fun `fresh store emits defaults before any write`() {
        val scope = dedicatedScope()

        val prefs = runBlocking { repository(freshFile("defaults"), scope).preferences.first() }

        assertEquals(ReaderPreferences(), prefs)
        scope.cancel()
    }

    @Test
    fun `set values persist to a fresh store over the same file`() {
        val file = freshFile("persist")
        val firstScope = dedicatedScope()

        runBlocking {
            val first = repository(file, firstScope)
            first.setTheme(Theme.DARK)
            first.setFontScale(1.4f)
            first.setReadingMode(ReadingMode.SCROLL)
            first.setPageAnimation(PageAnimation.FADE)
            // Read-back on the same store confirms the writes landed before
            // the scope is cancelled.
            val written = first.preferences.first()
            assertEquals(Theme.DARK, written.theme)
        }
        firstScope.cancel()

        val replayScope = dedicatedScope()
        val replayed = runBlocking { repository(file, replayScope).preferences.first() }

        assertEquals(Theme.DARK, replayed.theme)
        assertEquals(1.4f, replayed.fontScale)
        assertEquals(ReadingMode.SCROLL, replayed.readingMode)
        assertEquals(PageAnimation.FADE, replayed.pageAnimation)
        replayScope.cancel()
    }

    @Test
    fun `active flow emission reflects setter updates`() {
        val scope = dedicatedScope()

        runBlocking {
            val repository = repository(freshFile("updates"), scope)
            val emitted = mutableListOf<ReaderPreferences>()
            val collector = launch(Dispatchers.Default) {
                repository.preferences.take(2).toList(emitted)
            }
            // Give the collector its first (default) emission before mutating.
            delay(SETTLE_MILLIS)

            repository.setTheme(Theme.LIGHT)
            collector.join()

            assertEquals(2, emitted.size)
            assertEquals(Theme.LIGHT, emitted.last().theme)
        }
        scope.cancel()
    }

    @Test
    fun `reader preferences declares exactly four fields`() {
        val instanceFields = ReaderPreferences::class.java.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }

        assertEquals(4, instanceFields.size)
    }

    private companion object {
        const val SETTLE_MILLIS = 250L
    }
}
