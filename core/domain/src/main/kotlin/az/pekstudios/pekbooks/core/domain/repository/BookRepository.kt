package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.Flow
import java.io.File

/** Books that were opened one by one. They are copied, because the permission to read the file ends. */
interface BookRepository {

    /** The one that was opened last comes first. */
    val all: Flow<List<Book>>

    /** [address] comes from the other app. The same file is kept only once. */
    suspend fun add(address: String): PekResult<BookId>

    /** The copy of the book, only for reading. The book moves to the start of the list. */
    suspend fun file(id: BookId): PekResult<File>

    /** Deletes the copy. The file of the user stays where it is. */
    suspend fun remove(id: BookId)
}
