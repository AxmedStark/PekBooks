package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.BookDao
import az.pekstudios.pekbooks.core.database.BookRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class FakeBookDao : BookDao {
    private val books = MutableStateFlow(emptyList<BookRow>())
    private val sources = MutableStateFlow(emptyMap<String, String>())
    var error: SQLException? = null

    override fun all(): Flow<List<BookRow>> = error?.let { flow { throw it } } ?: books

    override suspend fun save(id: String, title: String, author: String?) = change { books ->
        listOf(BookRow(id, title, author, null)) + books.filter { it.id != id }
    }

    override suspend fun markOpened(id: String) = change { books -> books.sortedByDescending { it.id == id } }

    override suspend fun remove(id: String) = change { books -> books.filter { it.id != id } }

    override fun sources(): Flow<List<String>> = error?.let { flow { throw it } } ?: sources.map { it.keys.toList() }

    override suspend fun saveSource(address: String, bookId: String) {
        error?.let { throw it }
        sources.update { it + (address to bookId) }
    }

    override suspend fun removeSources(bookId: String) = sources.update { all -> all.filterValues { it != bookId } }

    private fun change(change: (List<BookRow>) -> List<BookRow>) {
        error?.let { throw it }
        books.update(change)
    }
}
