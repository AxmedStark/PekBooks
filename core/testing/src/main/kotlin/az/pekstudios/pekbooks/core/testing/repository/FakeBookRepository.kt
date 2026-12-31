package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.io.File

class FakeBookRepository : BookRepository {

    val added = mutableListOf<String>()
    val files = mutableMapOf<BookId, File>()
    var failure: PekResult.Failure? = null

    override suspend fun add(address: String): PekResult<BookId> = failure ?: run {
        added += address
        PekResult.Success(BookId("copy of $address"))
    }

    override suspend fun file(id: BookId): PekResult<File> =
        files[id]?.let { PekResult.Success(it) } ?: PekResult.Failure(DataError.File.Unavailable)
}
