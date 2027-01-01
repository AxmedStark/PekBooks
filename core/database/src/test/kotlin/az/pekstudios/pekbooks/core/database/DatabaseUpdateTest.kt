package az.pekstudios.pekbooks.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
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

    @Test
    fun `version 2 keeps its books`() = runTest {
        createVersion2()

        val database = DatabaseModule.provideDatabase(context)

        assertThat(database.bookDao().all().first()).containsExactly(BookRow("first", "Duck", "Ann", 0.2))
        assertThat(database.bookDao().sources().first()).isEmpty()
        database.close()
    }

    @Test
    fun `version 3 keeps its books and where they came from`() = runTest {
        createVersion3()

        val database = DatabaseModule.provideDatabase(context)

        assertThat(database.bookDao().all().first()).containsExactly(BookRow("first", "Duck", "Ann", 0.2))
        assertThat(database.bookDao().sources().first()).containsExactly("content://duck")
        assertThat(database.bookmarkDao().all("first").first()).isEmpty()
        database.close()
    }

    @Test
    fun `version 4 keeps its bookmarks`() = runTest {
        createVersion4()

        val database = DatabaseModule.provideDatabase(context)

        assertThat(database.bookDao().all().first()).containsExactly(BookRow("first", "Duck", "Ann", 0.2))
        assertThat(database.bookmarkDao().all("first").first())
            .containsExactly(BookmarkEntity("first", position = "{1}", title = "Egg", progress = 0.1))
        assertThat(database.textAlphabetDao().find("first")).isNull()
        database.close()
    }

    /** As it is written in schemas/1.json. */
    private fun createVersion1() = create(version = 1, hash = "a4ad1de080ad9ee64e6d42094dc03ca5")

    /** As it is written in schemas/2.json. */
    private fun createVersion2() = create(version = 2, hash = "f74b5cbfaa2e7c0832bf218cc4627a8b") { addBook() }

    /** As it is written in schemas/3.json. */
    private fun createVersion3() = create(version = 3, hash = "4b61aa05441a9df2b8aa823c26e1cf71") {
        addBookWithSource()
    }

    /** As it is written in schemas/4.json. */
    private fun createVersion4() = create(version = 4, hash = "2e1b6d9f0ac5ddaf0b1fe414df9dce03") {
        addBookWithSource()
        execSQL(
            "CREATE TABLE bookmark (bookId TEXT NOT NULL, position TEXT NOT NULL, title TEXT, " +
                "progress REAL NOT NULL, PRIMARY KEY(bookId, position))",
        )
        execSQL("INSERT INTO bookmark VALUES ('first', '{1}', 'Egg', 0.1)")
    }

    private fun SQLiteDatabase.addBookWithSource() {
        addBook()
        execSQL("CREATE TABLE book_source (address TEXT NOT NULL, bookId TEXT NOT NULL, PRIMARY KEY(address))")
        execSQL("CREATE INDEX index_book_source_bookId ON book_source (bookId)")
        execSQL("INSERT INTO book_source VALUES ('content://duck', 'first')")
    }

    private fun SQLiteDatabase.addBook() {
        execSQL(
            "CREATE TABLE book (id TEXT NOT NULL, title TEXT NOT NULL, author TEXT, openedAs INTEGER NOT NULL, " +
                "PRIMARY KEY(id))",
        )
        execSQL("INSERT INTO book VALUES ('first', 'Duck', 'Ann', 1)")
    }

    private fun create(version: Int, hash: String, more: SQLiteDatabase.() -> Unit = {}) =
        context.openOrCreateDatabase("pekbooks_db", Context.MODE_PRIVATE, null).use {
            it.execSQL(
                "CREATE TABLE reading_place (bookId TEXT NOT NULL, position TEXT NOT NULL, progress REAL, " +
                    "PRIMARY KEY(bookId))",
            )
            it.execSQL("INSERT INTO reading_place VALUES ('first', '{1}', 0.2)")
            it.more()
            it.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            it.execSQL("INSERT INTO room_master_table VALUES (42, '$hash')")
            it.version = version
        }
}
