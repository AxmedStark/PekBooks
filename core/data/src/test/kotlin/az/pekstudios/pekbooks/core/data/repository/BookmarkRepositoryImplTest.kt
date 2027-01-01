package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.BookmarkDao
import az.pekstudios.pekbooks.core.database.BookmarkEntity
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.Bookmark
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BookmarkRepositoryImplTest {

    private val dao = FakeBookmarkDao()
    private val repository = BookmarkRepositoryImpl(dao)

    @Test
    fun `a bookmark stays until it is removed`() = runTest {
        repository.add(BOOK, BOOKMARK)
        assertThat(repository.all(BOOK).firstOrNull()).containsExactly(BOOKMARK)

        repository.remove(BOOK, BOOKMARK)
        assertThat(repository.all(BOOK).firstOrNull()).isEqualTo(emptyList<Bookmark>())
    }

    /** For example because the phone has no space left. Reading has to go on. */
    @Test
    fun `a broken database does not stop the reading`() = runTest {
        dao.error = SQLException("disk full")

        repository.add(BOOK, BOOKMARK)
        repository.remove(BOOK, BOOKMARK)

        assertThat(repository.all(BOOK).firstOrNull()).isEqualTo(emptyList<Bookmark>())
    }

    private class FakeBookmarkDao : BookmarkDao {
        private val saved = MutableStateFlow(emptyList<BookmarkEntity>())
        var error: SQLException? = null

        override fun all(bookId: String): Flow<List<BookmarkEntity>> = saved.map { all ->
            error?.let { throw it }
            all.filter { it.bookId == bookId }
        }

        override suspend fun save(bookmark: BookmarkEntity) {
            error?.let { throw it }
            saved.value += bookmark
        }

        override suspend fun remove(bookId: String, position: String) {
            error?.let { throw it }
            saved.value = saved.value.filterNot { it.bookId == bookId && it.position == position }
        }
    }

    private companion object {
        val BOOK = BookId("copy:1")
        val BOOKMARK = Bookmark(position = """{"href":"c1.xhtml"}""", title = "One", progress = 0.4)
    }
}
