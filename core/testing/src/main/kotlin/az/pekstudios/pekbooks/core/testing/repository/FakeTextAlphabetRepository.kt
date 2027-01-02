package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.TextAlphabetRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.TextAlphabet

class FakeTextAlphabetRepository : TextAlphabetRepository {

    val alphabets = mutableMapOf<BookId, TextAlphabet?>()

    override suspend fun find(id: BookId): TextAlphabet? = alphabets[id]

    override suspend fun save(id: BookId, alphabet: TextAlphabet?) {
        alphabets[id] = alphabet
    }
}
