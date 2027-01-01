package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.TextAlphabetDao
import az.pekstudios.pekbooks.core.database.TextAlphabetEntity
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.TextAlphabet
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TextAlphabetRepositoryImplTest {

    private val dao = FakeTextAlphabetDao()
    private val repository = TextAlphabetRepositoryImpl(dao)

    @Test
    fun `the choice is kept until the app should guess again`() = runTest {
        assertThat(repository.find(BOOK)).isNull()

        repository.save(BOOK, TextAlphabet.CYRILLIC_KOI8)
        assertThat(repository.find(BOOK)).isEqualTo(TextAlphabet.CYRILLIC_KOI8)

        repository.save(BOOK, null)
        assertThat(repository.find(BOOK)).isNull()
        assertThat(dao.saved).isEmpty()
    }

    /** Another version of the app could have written it. */
    @Test
    fun `an unknown alphabet is no choice`() = runTest {
        dao.saved[BOOK.key] = "RUNES"

        assertThat(repository.find(BOOK)).isNull()
    }

    @Test
    fun `a broken database does not stop the reading`() = runTest {
        repository.save(BOOK, TextAlphabet.TURKISH)
        dao.error = SQLException("disk full")

        repository.save(BOOK, TextAlphabet.UNICODE)
        repository.save(BOOK, null)
        assertThat(repository.find(BOOK)).isNull()

        dao.error = null
        assertThat(repository.find(BOOK)).isEqualTo(TextAlphabet.TURKISH)
    }

    private class FakeTextAlphabetDao : TextAlphabetDao {
        val saved = mutableMapOf<String, String>()
        var error: SQLException? = null

        override suspend fun find(bookId: String): String? {
            error?.let { throw it }
            return saved[bookId]
        }

        override suspend fun save(alphabet: TextAlphabetEntity) {
            error?.let { throw it }
            saved[alphabet.bookId] = alphabet.alphabet
        }

        override suspend fun remove(bookId: String) {
            error?.let { throw it }
            saved.remove(bookId)
        }
    }

    private companion object {
        val BOOK = BookId("copy:1")
    }
}
