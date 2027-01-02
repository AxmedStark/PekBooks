package az.pekstudios.pekbooks.core.data.di

import az.pekstudios.pekbooks.core.data.repository.BookFolderRepositoryImpl
import az.pekstudios.pekbooks.core.data.repository.BookRepositoryImpl
import az.pekstudios.pekbooks.core.data.repository.BookmarkRepositoryImpl
import az.pekstudios.pekbooks.core.data.repository.CatalogRepositoryImpl
import az.pekstudios.pekbooks.core.data.repository.ReadingLookRepositoryImpl
import az.pekstudios.pekbooks.core.data.repository.ReadingPlaceRepositoryImpl
import az.pekstudios.pekbooks.core.data.repository.TextAlphabetRepositoryImpl
import az.pekstudios.pekbooks.core.domain.repository.BookFolderRepository
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.domain.repository.BookmarkRepository
import az.pekstudios.pekbooks.core.domain.repository.CatalogRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingLookRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingPlaceRepository
import az.pekstudios.pekbooks.core.domain.repository.TextAlphabetRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {

    @Binds
    @Singleton
    fun bindBookFolderRepository(impl: BookFolderRepositoryImpl): BookFolderRepository

    @Binds
    @Singleton
    fun bindBookRepository(impl: BookRepositoryImpl): BookRepository

    @Binds
    @Singleton
    fun bindBookmarkRepository(impl: BookmarkRepositoryImpl): BookmarkRepository

    @Binds
    @Singleton
    fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @Singleton
    fun bindReadingLookRepository(impl: ReadingLookRepositoryImpl): ReadingLookRepository

    @Binds
    @Singleton
    fun bindReadingPlaceRepository(impl: ReadingPlaceRepositoryImpl): ReadingPlaceRepository

    @Binds
    @Singleton
    fun bindTextAlphabetRepository(impl: TextAlphabetRepositoryImpl): TextAlphabetRepository
}
