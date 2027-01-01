package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.BookmarkDao
import az.pekstudios.pekbooks.core.database.BookmarkEntity
import az.pekstudios.pekbooks.core.domain.repository.BookmarkRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.Bookmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject

internal class BookmarkRepositoryImpl @Inject constructor(private val dao: BookmarkDao) : BookmarkRepository {

    override fun all(id: BookId): Flow<List<Bookmark>> = dao.all(id.key)
        .map { bookmarks -> bookmarks.map { Bookmark(it.position, it.title, it.progress) } }
        .catch { e ->
            if (e !is SQLException) throw e
            Timber.w(e, "The bookmarks could not be read")
            emit(emptyList())
        }

    override suspend fun add(id: BookId, bookmark: Bookmark) =
        change { dao.save(BookmarkEntity(id.key, bookmark.position, bookmark.title, bookmark.progress)) }

    override suspend fun remove(id: BookId, bookmark: Bookmark) = change { dao.remove(id.key, bookmark.position) }

    private suspend fun change(change: suspend () -> Unit) = try {
        change()
    } catch (e: SQLException) {
        Timber.w(e, "The bookmarks could not be changed")
    }
}
