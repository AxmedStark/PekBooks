package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import androidx.core.net.toUri
import az.pekstudios.pekbooks.core.data.book.BookCopies
import az.pekstudios.pekbooks.core.data.book.sourceOf
import az.pekstudios.pekbooks.core.database.BookDao
import az.pekstudios.pekbooks.core.database.BookRow
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.map
import az.pekstudios.platform.common.onSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.File
import javax.inject.Inject

internal class BookRepositoryImpl @Inject constructor(private val copies: BookCopies, private val dao: BookDao) :
    BookRepository {

    override val all: Flow<List<Book>> = dao.all()
        .map { books -> books.map { it.toBook() } }
        .catch { e ->
            if (e !is SQLException) throw e
            Timber.w(e, "The list of books could not be read")
            emit(emptyList())
        }
        // Looks for the covers.
        .flowOn(Dispatchers.IO)

    override suspend fun add(address: String): PekResult<BookId> = copies.add(address)
        .onSuccess { book ->
            changeList {
                dao.save(book.id.key, book.title, book.author)
                dao.saveSource(sourceOf(address.toUri()), book.id.key)
            }
        }
        .map { it.id }

    override suspend fun file(id: BookId): PekResult<File> =
        copies.find(id).onSuccess { changeList { dao.markOpened(id.key) } }

    /** First from the list: a book in it without its file could not be opened. */
    override suspend fun remove(id: BookId) {
        val isRemoved = changeList {
            dao.remove(id.key)
            dao.removeSources(id.key)
        }
        if (isRemoved) copies.remove(id)
    }

    private fun BookRow.toBook(): Book {
        val bookId = BookId(id)
        return Book(bookId, title, author, progress, copies.coverOf(bookId))
    }

    /** False when it failed, for example because the phone is full. A book can still be read then. */
    private suspend fun changeList(change: suspend () -> Unit): Boolean = try {
        change()
        true
    } catch (e: SQLException) {
        Timber.w(e, "The list of books could not be changed")
        false
    }
}
