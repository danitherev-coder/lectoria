package com.danitherev.lectoria.injection

import com.danitherev.lectoria.data.repository.LibraryRepository
import com.danitherev.lectoria.data.repository.ReadingProgressRepository
import com.danitherev.lectoria.data.repository.RoomLibraryRepository
import com.danitherev.lectoria.data.repository.RoomReadingProgressRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt bindings for repository implementations.
 *
 * Uses @Binds because there is no construction logic: the interface maps
 * directly onto its Room-backed implementation for the app's lifetime.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(
        impl: RoomLibraryRepository,
    ): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindReadingProgressRepository(
        impl: RoomReadingProgressRepository,
    ): ReadingProgressRepository
}
