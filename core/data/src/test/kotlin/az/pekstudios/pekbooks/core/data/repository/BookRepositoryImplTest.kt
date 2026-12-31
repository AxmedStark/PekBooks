package az.pekstudios.pekbooks.core.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.book.BookFileOpener
import az.pekstudios.pekbooks.core.data.book.BookCopies
import az.pekstudios.pekbooks.core.data.book.CopyLimits
import az.pekstudios.pekbooks.core.data.book.TestFileApp
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.testing.epubWith
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookRepositoryImplTest {

    private val fileApp = TestFileApp.start()
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val books = repository()

    /** The other app gives its file only for a while. */
    @Test
    fun `a book can be read when the other app does not give the file any more`() = runTest {
        val address = fileApp.addFile("1", KITAB)

        val id = books.add(address).getOrNull()!!
        fileApp.removeFile("1")

        assertThat(repository().file(id).getOrNull()!!.readBytes()).isEqualTo(KITAB)
    }

    @Test
    fun `the same file is kept only once`() = runTest {
        val first = books.add(fileApp.addFile("1", KITAB))
        val second = books.add(fileApp.addFile("2", KITAB))
        books.add(fileApp.addFile("3", epubWith("Other")))

        assertThat(second).isEqualTo(first)
        assertThat(filesOfTheApp()).hasSize(2)
    }

    @Test
    fun `a file that is no book is not kept`() = runTest {
        assertThat(
            books.add(fileApp.addFile("1", ByteArray(100))),
        ).isEqualTo(PekResult.Failure(DataError.File.Unsupported))
        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `a file that is gone and a path are not available`() = runTest {
        val own = File(context.cacheDir, "own.epub").apply { writeBytes(KITAB) }

        assertThat(books.add(fileApp.addressOf("gone"))).isEqualTo(UNAVAILABLE)
        assertThat(books.add(own.path)).isEqualTo(UNAVAILABLE)
        assertThat(books.add("file://${own.path}")).isEqualTo(UNAVAILABLE)
        assertThat(filesOfTheApp()).isEmpty()
    }

    /** Another app could send bytes without end. */
    @Test
    fun `a file that is too large is not kept, and the phone is never filled`() = runTest {
        val address = fileApp.addFile("1", KITAB)
        val tooLarge = PekResult.Failure(DataError.File.TooLarge)

        assertThat(repository(CopyLimits(bytes = KITAB.size - 1L)).add(address)).isEqualTo(tooLarge)
        assertThat(repository(CopyLimits(keepFree = Long.MAX_VALUE)).add(address)).isEqualTo(tooLarge)
        assertThat(filesOfTheApp()).isEmpty()
        assertThat(
            repository(CopyLimits(bytes = KITAB.size.toLong())).add(address),
        ).isInstanceOf(PekResult.Success::class.java)
    }

    @Test
    fun `an id that points out of the folder opens nothing`() = runTest {
        val id = books.add(fileApp.addFile("1", KITAB)).getOrNull()!!
        val hash = id.key.substringAfter(":")

        assertThat(books.file(BookId("copy:../books/$hash"))).isEqualTo(UNAVAILABLE)
        assertThat(books.file(BookId("copy:"))).isEqualTo(UNAVAILABLE)
        assertThat(books.file(BookId("copy:${"0".repeat(64)}"))).isEqualTo(UNAVAILABLE)
    }

    @Test
    fun `leaving in the middle stops the copy`() = runTest {
        val address = fileApp.addFile("1", KITAB)

        val job = launch { books.add(address) }
        fileApp.onQuestion = { job.cancel() }
        job.join()

        assertThat(filesOfTheApp()).isEmpty()
    }

    /** Android can end the app at any moment, also while it copies. */
    @Test
    fun `half a copy from an earlier start is cleaned up`() = runTest {
        File(context.filesDir, "books").apply { mkdirs() }.resolve("new-1").writeText("half")

        books.file(BookId("copy:${"0".repeat(64)}"))

        assertThat(filesOfTheApp()).isEmpty()
    }

    private fun repository(limits: CopyLimits = CopyLimits()) =
        BookRepositoryImpl(BookCopies(context, BookFileOpener(), limits))

    private fun filesOfTheApp() = File(context.filesDir, "books").walk().filter { it.isFile }.toList()

    private companion object {
        val KITAB = epubWith("Kitab")
        val UNAVAILABLE = PekResult.Failure(DataError.File.Unavailable)
    }
}
