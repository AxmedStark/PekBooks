package az.pekstudios.pekbooks.core.book

import android.app.Application
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.testing.TEST_PDF
import az.pekstudios.pekbooks.core.testing.drawPdfs
import az.pekstudios.pekbooks.core.testing.epubWith
import az.pekstudios.pekbooks.core.testing.openPdfs
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** What is inside a file decides, its name is never looked at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookOpenerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val opener = BookOpener(ApplicationProvider.getApplicationContext<Application>(), BookFileOpener())

    @Test
    fun `a PDF opens as pages, and closing lets its process go`() = runTest {
        drawPdfs(Color.RED, Color.GREEN)

        val book = opener.open(fileOf(TEST_PDF)).getOrNull() as BookFile.Pdf
        assertThat(book.pages.pageCount).isEqualTo(2)
        assertThat(openPdfs()).isEqualTo(1)

        book.close()
        assertThat(openPdfs()).isEqualTo(0)
    }

    @Test
    fun `an EPUB opens as text`() = runTest {
        val book = opener.open(fileOf(epubWith("Duck"))).getOrNull() as BookFile.Text

        assertThat(book.publication.metadata.title).isEqualTo("Duck")
    }

    @Test
    fun `a file that can't be opened says why`() = runTest {
        // Its process finds no pages.
        drawPdfs()

        assertThat(opener.open(fileOf(TEST_PDF))).isEqualTo(PekResult.Failure(DataError.File.Damaged))
        assertThat(opener.open(fileOf(ByteArray(100)))).isEqualTo(PekResult.Failure(DataError.File.Unsupported))
        assertThat(opener.open(File(folder.root, "gone"))).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
        assertThat(openPdfs()).isEqualTo(0)
    }

    private fun fileOf(bytes: ByteArray): File = folder.newFile().apply { writeBytes(bytes) }
}
