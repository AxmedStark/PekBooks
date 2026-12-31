package az.pekstudios.pekbooks.core.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.database.di.DatabaseModule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the user has read must not get lost when the app is updated. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseUpdateTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `version 1 keeps its places`() = runTest {
        createVersion1()

        val database = DatabaseModule.provideDatabase(context)

        assertThat(database.readingPlaceDao().find("first"))
            .isEqualTo(ReadingPlaceEntity("first", position = "{1}", progress = 0.2))
        assertThat(database.bookDao().all().first()).isEmpty()
        database.close()
    }

    /** As it is written in schemas/1.json. */
    private fun createVersion1() = context.openOrCreateDatabase("pekbooks_db", Context.MODE_PRIVATE, null).use {
        it.execSQL(
            "CREATE TABLE reading_place (bookId TEXT NOT NULL, position TEXT NOT NULL, progress REAL, " +
                "PRIMARY KEY(bookId))",
        )
        it.execSQL("INSERT INTO reading_place VALUES ('first', '{1}', 0.2)")
        it.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        it.execSQL("INSERT INTO room_master_table VALUES (42, 'a4ad1de080ad9ee64e6d42094dc03ca5')")
        it.version = 1
    }
}
