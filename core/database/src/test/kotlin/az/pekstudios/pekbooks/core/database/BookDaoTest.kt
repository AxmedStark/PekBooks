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
class BookDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        PekBooksDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.bookDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `the book that was opened last comes first`() = runTest {
        dao.save("a", "Duck", "Ann")
        dao.save("b", "Frog", null)
        assertThat(ids()).containsExactly("b", "a").inOrder()

        dao.markOpened("a")
        assertThat(ids()).containsExactly("a", "b").inOrder()

        dao.save("b", "Frog", null)
        assertThat(ids()).containsExactly("b", "a").inOrder()
    }

    @Test
    fun `a book shows how far it is read`() = runTest {
        dao.save("a", "Duck", "Ann")
        dao.save("b", "Frog", null)
        database.readingPlaceDao().save(ReadingPlaceEntity("a", position = "{}", progress = 0.4))

        assertThat(dao.all().first())
            .containsExactly(BookRow("b", "Frog", null, null), BookRow("a", "Duck", "Ann", 0.4)).inOrder()
    }

    @Test
    fun `a removed book is gone, and the others stay`() = runTest {
        dao.save("a", "Duck", null)
        dao.save("b", "Frog", null)

        dao.remove("a")
        dao.markOpened("a")

        assertThat(ids()).containsExactly("b")
    }

    private suspend fun ids() = dao.all().first().map { it.id }
}
