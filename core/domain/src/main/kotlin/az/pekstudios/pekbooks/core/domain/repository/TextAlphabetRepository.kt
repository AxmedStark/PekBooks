package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.TextAlphabet

/** The alphabets that the user chose for text files. A problem here never stops the reading. */
interface TextAlphabetRepository {

    /** Null when the app should guess it. */
    suspend fun find(id: BookId): TextAlphabet?

    suspend fun save(id: BookId, alphabet: TextAlphabet?)
}
