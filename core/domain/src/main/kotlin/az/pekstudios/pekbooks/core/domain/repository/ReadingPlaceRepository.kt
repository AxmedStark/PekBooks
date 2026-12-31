package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingPlace

/** Where the user stopped in each book. A problem here never stops the reading. */
interface ReadingPlaceRepository {

    /** Null for a book that was never opened. */
    suspend fun find(id: BookId): ReadingPlace?

    suspend fun save(id: BookId, place: ReadingPlace)
}
