package com.danitherev.lectoria.injection

import com.danitherev.lectoria.data.repository.InMemoryLibraryRepository
import com.danitherev.lectoria.data.repository.LibraryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt bindings for repository implementations.
 *
 * Uses @Binds because there is no construction logic: the interface maps
 * directly onto its in-memory implementation for the app's lifetime.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(
        impl: InMemoryLibraryRepository,
    ): LibraryRepository
}
