package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.PekResult
import java.io.File

/** Books that were opened one by one. They are copied, because the permission to read the file ends. */
interface BookRepository {

    /** [address] comes from the other app. The same file is kept only once. */
    suspend fun add(address: String): PekResult<BookId>

    /** The copy of the book. Only for reading. */
    suspend fun file(id: BookId): PekResult<File>
}
