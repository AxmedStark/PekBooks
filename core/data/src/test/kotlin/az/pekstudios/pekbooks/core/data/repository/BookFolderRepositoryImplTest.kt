package az.pekstudios.pekbooks.core.data.repository

import android.app.Application
import android.database.SQLException
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.book.BookFileOpener
import az.pekstudios.pekbooks.core.book.BookOpener
import az.pekstudios.pekbooks.core.data.book.BookCopies
import az.pekstudios.pekbooks.core.data.book.BookCovers
import az.pekstudios.pekbooks.core.data.book.TestFolderApp
import az.pekstudios.pekbooks.core.testing.epubWith
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookFolderRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val fileApp = TestFolderApp.start()
    private val dao = FakeBookDao()
    private val folder = BookFolderRepositoryImpl(context, dao)
    private val books =
        BookRepositoryImpl(BookCopies(context, BookOpener(context, BookFileOpener()), BookCovers(context)), dao)

    @Test
    fun `at first no folder is chosen, and it can be removed again`() = runTest {
        assertThat(folder.books().first()).isEqualTo(PekResult.Success(null))

        folder.choose(TestFolderApp.address)
        assertThat(titles()).isEmpty()

        folder.remove()
        assertThat(folder.books().first()).isEqualTo(PekResult.Success(null))
    }

    @Test
    fun `it finds the books, in the order a person expects`() = runTest {
        listOf(
            "Duck 10.epub",
            "Duck 9.EPUB",
            "Duck 11.fb2",
            "Duck 12.TXT",
            "Duck 13.pdf",
            "Утка.FB2.zip",
            "photos.zip",
            "a.jpg",
            "epub",
        )
            .forEach { fileApp.addFile(it) }

        folder.choose(TestFolderApp.address)

        assertThat(titles()).containsExactly("Duck 9", "Duck 10", "Duck 11", "Duck 12", "Duck 13", "Утка").inOrder()
    }

    @Test
    fun `an opened book is only in the list of books, until it is removed there`() = runTest {
        fileApp.addFile("Duck.epub", epubWith("Duck"))
        fileApp.addFile("Frog.epub", epubWith("Frog"))
        folder.choose(TestFolderApp.address)
        val address = folder.books().first().getOrNull()!!.first().address

        val duck = books.add(address).getOrNull()!!
        assertThat(titles()).containsExactly("Frog")

        books.remove(duck)
        assertThat(titles()).containsExactly("Duck", "Frog").inOrder()
    }

    /** Android's file picker gives the same file another address. */
    @Test
    fun `a book that was opened alone is not in the folder again`() = runTest {
        fileApp.addFile("Duck.epub", epubWith("Duck"))
        folder.choose(TestFolderApp.address)

        books.add(TestFolderApp.addressOfFile("Duck.epub"))

        assertThat(titles()).isEmpty()
    }

    @Test
    fun `a file that is no book stays in the folder`() = runTest {
        fileApp.addFile("Duck.epub", ByteArray(100))
        folder.choose(TestFolderApp.address)

        books.add(folder.books().first().getOrNull()!!.first().address)

        assertThat(titles()).containsExactly("Duck")
    }

    /** For example on a memory card that was taken out. */
    @Test
    fun `a folder that is gone says so`() = runTest {
        folder.choose(TestFolderApp.address.replace("books", "gone"))

        assertThat(folder.books().first()).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `a broken list of books does not hide the folder`() = runTest {
        fileApp.addFile("Duck.epub")
        folder.choose(TestFolderApp.address)
        dao.error = SQLException("disk full")

        assertThat(titles()).containsExactly("Duck")
    }

    private suspend fun titles() = folder.books().first().getOrNull()?.map { it.title }
}
