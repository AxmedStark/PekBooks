package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.ReadingPlaceRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingPlace

class FakeReadingPlaceRepository : ReadingPlaceRepository {

    val places = mutableMapOf<BookId, ReadingPlace>()

    override suspend fun find(id: BookId): ReadingPlace? = places[id]

    override suspend fun save(id: BookId, place: ReadingPlace) {
        places[id] = place
    }
}
