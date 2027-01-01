package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.BookmarkRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.Bookmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeBookmarkRepository : BookmarkRepository {

    val bookmarks = MutableStateFlow(emptyMap<BookId, List<Bookmark>>())

    override fun all(id: BookId): Flow<List<Bookmark>> = bookmarks.map { it[id].orEmpty() }

    override suspend fun add(id: BookId, bookmark: Bookmark) =
        bookmarks.update { it + (id to (it[id].orEmpty() + bookmark).sortedBy(Bookmark::progress)) }

    override suspend fun remove(id: BookId, bookmark: Bookmark) =
        bookmarks.update { it + (id to it[id].orEmpty() - bookmark) }
}
