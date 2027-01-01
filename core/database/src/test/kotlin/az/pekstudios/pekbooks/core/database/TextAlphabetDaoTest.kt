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
class TextAlphabetDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        PekBooksDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.textAlphabetDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `every book has its own alphabet, and the last choice counts`() = runTest {
        dao.save(TextAlphabetEntity("first", "TURKISH"))
        dao.save(TextAlphabetEntity("second", "UNICODE"))
        dao.save(TextAlphabetEntity("first", "CYRILLIC_DOS"))

        assertThat(dao.find("first")).isEqualTo("CYRILLIC_DOS")
        assertThat(dao.find("second")).isEqualTo("UNICODE")
        assertThat(dao.find("third")).isNull()
    }

    @Test
    fun `without a choice the app guesses again`() = runTest {
        dao.save(TextAlphabetEntity("first", "TURKISH"))
        dao.save(TextAlphabetEntity("second", "UNICODE"))

        dao.remove("first")

        assertThat(dao.find("first")).isNull()
        assertThat(dao.find("second")).isEqualTo("UNICODE")
    }
}
