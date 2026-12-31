package az.pekstudios.pekbooks.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import az.pekstudios.pekbooks.core.model.BookFont
import az.pekstudios.pekbooks.core.model.PageColors
import az.pekstudios.pekbooks.core.model.PageMargins
import az.pekstudios.pekbooks.core.model.ReadingLook
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class ReadingLookRepositoryImplTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `without a choice the look is normal`() = runTest {
        assertThat(ReadingLookRepositoryImpl(settings()).look.first()).isEqualTo(ReadingLook())
    }

    @Test
    fun `every choice is remembered`() = runTest {
        val looks = ReadingLookRepositoryImpl(settings())
        val look = ReadingLook(textSize = 140, BookFont.SERIF, PageColors.SEPIA, PageMargins.WIDE)

        looks.save(look)
        assertThat(looks.look.first()).isEqualTo(look)

        looks.save(look.copy(colors = null))
        assertThat(looks.look.first()).isEqualTo(look.copy(colors = null))
    }

    @Test
    fun `values of another version of the app count as not chosen`() = runTest {
        val settings = settings()
        settings.edit {
            it[stringPreferencesKey("font")] = "COMIC"
            it[stringPreferencesKey("colors")] = "PINK"
            it[intPreferencesKey("text_size")] = 9000
        }

        assertThat(ReadingLookRepositoryImpl(settings).look.first())
            .isEqualTo(ReadingLook(textSize = ReadingLook.LARGEST_TEXT))
    }

    @Test
    fun `a full or broken phone does not stop the reading`() = runTest {
        val looks = ReadingLookRepositoryImpl(BrokenSettings)

        looks.save(ReadingLook(textSize = 140))

        assertThat(looks.look.first()).isEqualTo(ReadingLook())
    }

    private fun TestScope.settings(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "test.preferences_pb") }

    private object BrokenSettings : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("broken") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            throw IOException("disk full")
    }
}
