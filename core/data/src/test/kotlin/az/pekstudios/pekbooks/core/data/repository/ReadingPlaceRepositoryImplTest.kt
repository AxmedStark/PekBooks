package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.ReadingPlaceDao
import az.pekstudios.pekbooks.core.database.ReadingPlaceEntity
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingPlace
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ReadingPlaceRepositoryImplTest {

    private val dao = FakeReadingPlaceDao()
    private val repository = ReadingPlaceRepositoryImpl(dao)

    @Test
    fun `a book goes on where the user stopped`() = runTest {
        repository.save(BOOK, PLACE)

        assertThat(repository.find(BOOK)).isEqualTo(PLACE)
    }

    @Test
    fun `a new book has no place yet`() = runTest {
        assertThat(repository.find(BOOK)).isNull()
    }

    /** For example because the phone has no space left. Reading has to go on. */
    @Test
    fun `a broken database does not stop the reading`() = runTest {
        dao.error = SQLException("disk full")

        repository.save(BOOK, PLACE)

        assertThat(repository.find(BOOK)).isNull()
    }

    private class FakeReadingPlaceDao : ReadingPlaceDao {
        private val saved = mutableMapOf<String, ReadingPlaceEntity>()
        var error: SQLException? = null

        override suspend fun find(bookId: String): ReadingPlaceEntity? {
            error?.let { throw it }
            return saved[bookId]
        }

        override suspend fun save(place: ReadingPlaceEntity) {
            error?.let { throw it }
            saved[place.bookId] = place
        }
    }

    private companion object {
        val BOOK = BookId("copy:1")
        val PLACE = ReadingPlace(position = """{"href":"c1.xhtml"}""", progress = 0.4)
    }
}
