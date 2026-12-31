package az.pekstudios.pekbooks.core.data.repository

import az.pekstudios.pekbooks.core.data.book.BookCopies
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.PekResult
import java.io.File
import javax.inject.Inject

internal class BookRepositoryImpl @Inject constructor(private val copies: BookCopies) : BookRepository {

    override suspend fun add(address: String): PekResult<BookId> = copies.add(address)

    override suspend fun file(id: BookId): PekResult<File> = copies.find(id)
}
