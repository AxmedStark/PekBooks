package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.Bookmark
import kotlinx.coroutines.flow.Flow

/** The marked pages of each book. A problem here never stops the reading. */
interface BookmarkRepository {

    /** In the order of the book. */
    fun all(id: BookId): Flow<List<Bookmark>>

    suspend fun add(id: BookId, bookmark: Bookmark)

    suspend fun remove(id: BookId, bookmark: Bookmark)
}
