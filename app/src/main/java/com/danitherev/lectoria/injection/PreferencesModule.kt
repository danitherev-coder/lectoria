package com.danitherev.lectoria.injection

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.danitherev.lectoria.data.repository.DataStoreReaderPreferencesRepository
import com.danitherev.lectoria.data.repository.ReaderPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val READER_PREFERENCES_NAME = "reader_preferences"

private val Context.readerPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = READER_PREFERENCES_NAME,
)

/**
 * Hilt wiring for reader preferences.
 *
 * Context lives only in this injection layer (rule R11); a single DataStore
 * instance serves the app's lifetime per DataStore's own contract.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {

    @Binds
    @Singleton
    abstract fun bindReaderPreferencesRepository(
        impl: DataStoreReaderPreferencesRepository,
    ): ReaderPreferencesRepository

    companion object {
        @Provides
        @Singleton
        fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            context.readerPreferencesDataStore
    }
}
