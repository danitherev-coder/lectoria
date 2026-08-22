package com.danitherev.lectoria.injection

import android.content.Context
import androidx.room.Room
import com.danitherev.lectoria.core.database.AppDatabase
import com.danitherev.lectoria.core.database.BookDao
import com.danitherev.lectoria.core.database.ReadingProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt providers for Room. Context lives only in this injection layer
 * (rule R11); a singleton database serves the app's lifetime.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "lectoria.db"

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME).build()

    @Provides
    fun provideBookDao(database: AppDatabase): BookDao = database.bookDao()

    @Provides
    fun provideReadingProgressDao(database: AppDatabase): ReadingProgressDao =
        database.readingProgressDao()
}
