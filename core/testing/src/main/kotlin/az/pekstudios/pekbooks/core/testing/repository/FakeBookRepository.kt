package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

class FakeBookRepository : BookRepository {

    override val all = MutableStateFlow(emptyList<Book>())
    val added = mutableListOf<String>()
    val files = mutableMapOf<BookId, File>()
    var failure: PekResult.Failure? = null

    override suspend fun add(address: String): PekResult<BookId> = failure ?: run {
        added += address
        PekResult.Success(BookId("copy of $address"))
    }

    override suspend fun file(id: BookId): PekResult<File> =
        files[id]?.let { PekResult.Success(it) } ?: PekResult.Failure(DataError.File.Unavailable)

    override suspend fun remove(id: BookId) = all.update { books -> books.filter { it.id != id } }
}
