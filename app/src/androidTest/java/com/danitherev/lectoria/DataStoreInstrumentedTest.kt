package com.danitherev.lectoria

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.danitherev.lectoria.core.preferences.ReaderPreferences
import com.danitherev.lectoria.core.preferences.Theme
import com.danitherev.lectoria.data.repository.DataStoreReaderPreferencesRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented preference scenarios (spec §14): defaults before any write
 * and persistence across a simulated app restart on a real device.
 * Run via: ./gradlew :app:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class DataStoreInstrumentedTest {

    private val context: Context =
        InstrumentationRegistry.getInstrumentation().targetContext

    private fun repository(file: File, scope: CoroutineScope): DataStoreReaderPreferencesRepository {
        val dataStore: DataStore<Preferences> =
            PreferenceDataStoreFactory.create(scope = scope) { file }
        return DataStoreReaderPreferencesRepository(dataStore)
    }

    @Test
    fun freshStoreEmitsDefaults(): Unit = runBlocking {
        val file = File(context.cacheDir, "instrumented-defaults.preferences_pb").apply { delete() }
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

        val prefs = repository(file, scope).preferences.first()

        assertEquals(ReaderPreferences(), prefs)
    }

    @Test
    fun valuesPersistAcrossRestartedStore(): Unit = runBlocking {
        val file = File(context.cacheDir, "instrumented-persist.preferences_pb").apply { delete() }
        val firstScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        repository(file, firstScope).setTheme(Theme.DARK)
        firstScope.cancel()

        val replayScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val replayed = repository(file, replayScope).preferences.first()

        assertEquals(Theme.DARK, replayed.theme)
    }
}
