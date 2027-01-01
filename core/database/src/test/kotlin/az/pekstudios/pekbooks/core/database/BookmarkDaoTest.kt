package az.pekstudios.pekbooks.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookmarkDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        PekBooksDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.bookmarkDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `every book has its own bookmarks, in the order of the book`() = runTest {
        dao.save(LATE)
        dao.save(EARLY)
        dao.save(EARLY.copy(bookId = "second"))

        assertThat(dao.all("first").first()).containsExactly(EARLY, LATE).inOrder()
        assertThat(dao.all("second").first()).containsExactly(EARLY.copy(bookId = "second"))
        assertThat(dao.all("third").first()).isEmpty()
    }

    @Test
    fun `the same place is there only once`() = runTest {
        dao.save(EARLY)
        dao.save(EARLY.copy(title = "New"))

        assertThat(dao.all("first").first()).containsExactly(EARLY.copy(title = "New"))
    }

    @Test
    fun `only the bookmark of this book is removed`() = runTest {
        dao.save(EARLY)
        dao.save(LATE)
        dao.save(EARLY.copy(bookId = "second"))

        dao.remove("first", EARLY.position)

        assertThat(dao.all("first").first()).containsExactly(LATE)
        assertThat(dao.all("second").first()).hasSize(1)
    }

    private companion object {
        val EARLY = BookmarkEntity("first", position = "{1}", title = "One", progress = 0.1)
        val LATE = BookmarkEntity("first", position = "{2}", title = null, progress = 0.9)
    }
}
