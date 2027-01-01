package az.pekstudios.pekbooks.core.database.di

import android.content.Context
import androidx.room.Room
import az.pekstudios.pekbooks.core.database.BookDao
import az.pekstudios.pekbooks.core.database.BookmarkDao
import az.pekstudios.pekbooks.core.database.PekBooksDatabase
import az.pekstudios.pekbooks.core.database.ReadingPlaceDao
import az.pekstudios.pekbooks.core.database.TextAlphabetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PekBooksDatabase =
        Room.databaseBuilder(context, PekBooksDatabase::class.java, "pekbooks_db").build()

    @Provides
    fun provideReadingPlaceDao(database: PekBooksDatabase): ReadingPlaceDao = database.readingPlaceDao()

    @Provides
    fun provideBookDao(database: PekBooksDatabase): BookDao = database.bookDao()

    @Provides
    fun provideBookmarkDao(database: PekBooksDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun provideTextAlphabetDao(database: PekBooksDatabase): TextAlphabetDao = database.textAlphabetDao()
}
