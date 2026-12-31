package az.pekstudios.pekbooks.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingPlaceDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        PekBooksDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.readingPlaceDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `every book has its own place`() = runTest {
        dao.save(ReadingPlaceEntity("first", position = "{1}", progress = 0.2))
        dao.save(ReadingPlaceEntity("second", position = "{2}", progress = null))

        assertThat(dao.find("first")).isEqualTo(ReadingPlaceEntity("first", position = "{1}", progress = 0.2))
        assertThat(dao.find("second")).isEqualTo(ReadingPlaceEntity("second", position = "{2}", progress = null))
        assertThat(dao.find("third")).isNull()
    }

    @Test
    fun `reading on replaces the old place`() = runTest {
        dao.save(ReadingPlaceEntity("first", position = "{1}", progress = 0.2))
        dao.save(ReadingPlaceEntity("first", position = "{2}", progress = 0.3))

        assertThat(dao.find("first")?.position).isEqualTo("{2}")
    }
}
