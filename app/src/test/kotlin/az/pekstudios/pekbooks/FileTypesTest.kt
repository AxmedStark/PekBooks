package az.pekstudios.pekbooks

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** For which files Android offers "Open with PekBooks". */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FileTypesTest {

    @Test
    fun `books are recognized by their type`() {
        val types = listOf(
            "application/epub+zip",
            "application/x-fictionbook+xml",
            "application/x-fictionbook",
            "application/fb2",
            "text/fb2+xml",
            "text/plain",
            "application/pdf",
        )

        assertThat(types.filterNot { isOffered("$FILES/17", it) }).isEmpty()
    }

    /** Many phones and apps don't know the types of books. The test can't see names with two points, a phone can. */
    @Test
    fun `books of an unknown type are recognized by their name`() {
        val names = listOf("Duck.epub", "Duck.fb2", "Duck.fb2.zip", "Duck.txt", "Duck.pdf")

        assertThat(names.filterNot { isOffered("$FILES/$it", "application/octet-stream") }).isEmpty()
        assertThat(isOffered("$FILES/Duck.fb2.zip", "application/zip")).isTrue()
        assertThat(isOffered("$FILES/Duck.fb2", "text/xml")).isTrue()
    }

    @Test
    @Config(sdk = [28])
    fun `older phones look at the name too`() {
        val names = listOf("Duck.epub", "Duck.fb2", "Duck.fb2.zip", "Duck.txt", "Duck.pdf")

        assertThat(names.filterNot { isOffered("$FILES/$it", "application/octet-stream") }).isEmpty()
    }

    @Test
    fun `other files are left to other apps`() {
        assertThat(isOffered("$FILES/17", "application/octet-stream")).isFalse()
        assertThat(isOffered("$FILES/letters.zip", "application/zip")).isFalse()
        assertThat(isOffered("$FILES/duck.png", "image/png")).isFalse()
        assertThat(isOffered("$FILES/duck.html", "text/html")).isFalse()
    }

    /** The app has no right to use the internet, and gets files only through the app that has them. */
    @Test
    fun `links and paths are not offered`() {
        assertThat(isOffered("https://books.example/Duck.epub", "application/epub+zip")).isFalse()
        assertThat(isOffered("file:///sdcard/Duck.epub", "application/epub+zip")).isFalse()
    }

    private fun isOffered(address: String, type: String): Boolean {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(address), type)
            .addCategory(Intent.CATEGORY_DEFAULT)
            .setPackage(app.packageName)
        return app.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
    }

    private companion object {
        const val FILES = "content://files.example/document"
    }
}
