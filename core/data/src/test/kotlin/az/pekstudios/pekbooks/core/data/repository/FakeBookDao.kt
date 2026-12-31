package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.BookDao
import az.pekstudios.pekbooks.core.database.BookRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

internal class FakeBookDao : BookDao {
    private val books = MutableStateFlow(emptyList<BookRow>())
    var error: SQLException? = null

    override fun all(): Flow<List<BookRow>> = error?.let { flow { throw it } } ?: books

    override suspend fun save(id: String, title: String, author: String?) = change { books ->
        listOf(BookRow(id, title, author, null)) + books.filter { it.id != id }
    }

    override suspend fun markOpened(id: String) = change { books -> books.sortedByDescending { it.id == id } }

    override suspend fun remove(id: String) = change { books -> books.filter { it.id != id } }

    private fun change(change: (List<BookRow>) -> List<BookRow>) {
        error?.let { throw it }
        books.update(change)
    }
}
