package az.pekstudios.pekbooks.core.data.repository

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.book.BookFileOpener
import az.pekstudios.pekbooks.core.book.BookOpener
import az.pekstudios.pekbooks.core.data.book.BookCopies
import az.pekstudios.pekbooks.core.data.book.BookCovers
import az.pekstudios.pekbooks.core.data.book.TestFileApp
import az.pekstudios.pekbooks.core.testing.TEST_PDF
import az.pekstudios.pekbooks.core.testing.drawPdfs
import az.pekstudios.pekbooks.core.testing.epubWith
import az.pekstudios.pekbooks.core.testing.openPdfs
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.Base64
import java.util.zip.CRC32

/** With real pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class BookCoverTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val fileApp = TestFileApp.start()
    private val books =
        BookRepositoryImpl(
            BookCopies(context, BookOpener(context, BookFileOpener()), BookCovers(context)),
            FakeBookDao(),
        )

    @Test
    fun `the cover of a book is kept small`() = runTest {
        val cover = coverOf(epubWith("Duck", cover = picture(1600, 2400)))!!

        val picture = BitmapFactory.decodeFile(cover.path)
        assertThat(picture.width to picture.height).isEqualTo(400 to 600)
    }

    @Test
    fun `an FB2 has a cover too`() = runTest {
        val picture = Base64.getEncoder().encodeToString(picture(200, 300))
        val book = """
            <FictionBook xmlns:l="http://www.w3.org/1999/xlink"><description><title-info>
            <coverpage><image l:href="#c"/></coverpage></title-info></description>
            <body><section><p>Text</p></section></body><binary id="c">$picture</binary></FictionBook>
        """.trimIndent()

        assertThat(BitmapFactory.decodeFile(coverOf(book.toByteArray())!!.path).width).isEqualTo(200)
    }

    @Test
    fun `the first page of a PDF is its cover`() = runTest {
        drawPdfs(Color.RED, Color.GREEN)

        val picture = BitmapFactory.decodeFile(coverOf(TEST_PDF)!!.path)

        assertThat(picture.width).isEqualTo(320)
        // A JPEG is never exact.
        assertThat(Color.red(picture.getPixel(5, 5))).isGreaterThan(240)
        assertThat(Color.green(picture.getPixel(5, 5))).isLessThan(15)
        assertThat(openPdfs()).isEqualTo(0)
    }

    @Test
    fun `a book with a broken cover or none can still be read`() = runTest {
        assertThat(coverOf(epubWith("None"))).isNull()
        assertThat(coverOf(epubWith("Broken", cover = "no picture".toByteArray()))).isNull()
    }

    /** It would need 14 GB of memory. */
    @Test
    fun `a cover that claims to be huge is refused`() = runTest {
        val huge = picture(10, 10).also { it.claimSize(60_000) }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(huge, 0, huge.size, options)
        assertThat(options.outWidth).isEqualTo(60_000)

        assertThat(coverOf(epubWith("Huge", cover = huge))).isNull()
    }

    @Test
    fun `the cover is removed with its book`() = runTest {
        val cover = coverOf(epubWith("Duck", cover = picture(20, 30)))!!

        books.remove(books.all.first().single().id)

        assertThat(cover.exists()).isFalse()
        assertThat(cover.parentFile!!.list()).isEmpty()
    }

    private suspend fun coverOf(book: ByteArray): File? {
        books.add(fileApp.addFile("book", book))
        return books.all.first().first().cover
    }

    private fun picture(width: Int, height: Int): ByteArray = ByteArrayOutputStream().also {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }.toByteArray()

    /** Changes the size at the start of a PNG, and the checksum after it. */
    private fun ByteArray.claimSize(size: Int) {
        val buffer = ByteBuffer.wrap(this)
        buffer.putInt(16, size).putInt(20, size)
        buffer.putInt(29, CRC32().also { it.update(this, 12, 17) }.value.toInt())
    }
}
