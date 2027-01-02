package az.pekstudios.pekbooks.core.book

import android.os.ParcelFileDescriptor
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.UNPACKED_SIZE
import az.pekstudios.platform.testing.withListEntry
import az.pekstudios.platform.testing.zipOf
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.readium.r2.shared.InternalReadiumApi
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.archive.archive
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookFileOpenerTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a book opens with its title and chapters`() = runBlocking<Unit> {
        val book = opened(epub())

        assertThat(book.metadata.title).isEqualTo("Kitab")
        assertThat(book.readingOrder.map { it.url().toString() })
            .containsExactly("OPS/c1.xhtml", "OPS/%C9%99.xhtml")
            .inOrder()
        assertThat(book.text("OPS/%C9%99.xhtml")).contains("Second")
    }

    /** Readium takes the function that cleans in two places, and silently ignores one of them. */
    @Test
    fun `Readium gets only clean files`() = runBlocking<Unit> {
        val book = opened(epub())

        listOf("OPS/c1.xhtml", "OPS/s.svg", "OPS/a.css", "OPS/hidden.png", "OPS/utf16.bin").forEach {
            assertThat(book.text(it).replace("\u0000", "")).doesNotContain("spy.test")
        }
        assertThat(book.text("OPS/c1.xhtml")).contains(RULES_FOR_PAGE)
    }

    @Test
    fun `other files of the book are not changed`() = runBlocking<Unit> {
        assertThat(opened(epub()).bytes("OPS/a.png")).isEqualTo(PICTURE)
    }

    /** The way [safeAddress] writes a name has to lead to the file again. */
    @Test
    fun `a file with unusual signs in its name is found`() = runBlocking<Unit> {
        assertThat(opened(epub()).bytes("OPS/" + safeAddress("map%20[2].png"))).isEqualTo(PICTURE)
    }

    @Test
    fun `names that point out of the book are ignored`() = runBlocking<Unit> {
        val book = opened(epub("../out.xhtml" to PAGE, "/root.xhtml" to PAGE, "a\\b.xhtml" to PAGE))

        assertThat(book.fileNames().filter { "out" in it || "root" in it || "b.xhtml" in it }).isEmpty()
    }

    @Test
    fun `a book cannot bring its own copy of the scripts`() = runBlocking<Unit> {
        val name = "readium/scripts/readium-reflowable.js"
        val book = opened(epub(name to PAGE, "./$name" to PAGE, "OPS/../$name" to PAGE))

        assertThat(book.fileNames().filter { "readium" in it }).isEmpty()
    }

    @Test
    fun `a file that is no book says so`() {
        assertThat(problemOf(PICTURE)).isEqualTo(DataError.File.Unsupported)
        assertThat(problemOf(ByteArray(0))).isEqualTo(DataError.File.Unsupported)
        assertThat(problemOf(zipOf("a.png" to PICTURE))).isEqualTo(DataError.File.Unsupported)
    }

    @Test
    fun `a broken book says so`() {
        val noList = zipOf("META-INF/container.xml" to "<container".toByteArray())

        assertThat(problemOf(epub().copyOf(400))).isEqualTo(DataError.File.Damaged)
        assertThat(problemOf(noList)).isEqualTo(DataError.File.Damaged)
        assertThat(problemOf(zipOf("META-INF/container.xml" to CONTAINER))).isEqualTo(DataError.File.Damaged)
    }

    /** Readium goes down into every chapter of the list, and there is no room for that many. */
    @Test
    fun `chapters inside of chapters without an end do not crash`() {
        val deep = "<ol><li><a href=\"c1.xhtml\">x</a>".repeat(DEEP) + "</li></ol>".repeat(DEEP)
        val contents = page("<nav epub:type=\"toc\">$deep</nav>").decodeToString()
            .replace("<html", "<html xmlns:epub=\"http://www.idpf.org/2007/ops\"")
        val list = BOOK.decodeToString().replace(
            "<manifest>",
            "<manifest><item id=\"n\" href=\"n.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>",
        )

        val book = epub("OPS/b.opf" to list.toByteArray(), "OPS/n.xhtml" to contents.toByteArray())

        assertThat(problemOf(book)).isEqualTo(DataError.File.Damaged)
    }

    @Test
    fun `a book with copy protection says so, but mixed fonts are fine`() = runBlocking<Unit> {
        val locked = encryption("http://www.w3.org/2001/04/xmlenc#aes256-cbc")
        val fonts = encryption("http://www.idpf.org/2008/embedding")

        assertThat(problemOf(epub("META-INF/encryption.xml" to locked))).isEqualTo(DataError.File.Protected)
        assertThat(opened(epub("META-INF/encryption.xml" to fonts)).metadata.title).isEqualTo("Kitab")
    }

    @Test
    fun `a book that asks for too much does not open`() {
        val huge = zipOf("META-INF/container.xml" to CONTAINER)
            .withListEntry { start -> putInt(start + UNPACKED_SIZE, 1 shl 30) }

        assertThat(problemOf(huge)).isEqualTo(DataError.File.TooLarge)
        assertThat(problemOf(epub(), BookLimits(files = 3))).isEqualTo(DataError.File.TooLarge)
    }

    @Test
    fun `a chapter that is too long is not shown`() = runBlocking<Unit> {
        val book = opened(epub(), BookLimits(pageBytes = 100))

        assertThat(checkNotNull(book.get(checkNotNull(Url("OPS/c1.xhtml")))).read().isFailure).isTrue()
    }

    /** Otherwise Readium cleans every page on the main thread, only to count its signs. */
    @Test
    fun `the length of a page is known without reading it`() = runBlocking<Unit> {
        val text = "Chapter 1\nA duck.".toByteArray()

        assertThat(opened(epub()).knownLength("OPS/%C9%99.xhtml")).isEqualTo(PAGE.size)
        assertThat(opened(text).knownLength("0.xhtml")).isGreaterThan(text.size)
    }

    /** A zip can say anything about its files, and Readium makes a list as long as the book. */
    @Test
    fun `a book cannot pretend to be endless`() = runBlocking<Unit> {
        val huge = epub().withListEntry(index = 3) { start -> putInt(start + UNPACKED_SIZE, 1 shl 30) }
        val book = opened(huge, BookLimits(countedBytes = 1000))

        assertThat(book.fileNames().sumOf { book.knownLength(it) }).isIn(1..1000)
    }

    @Test
    fun `a file of the app opens, and one that is gone says so`() = runBlocking<Unit> {
        val file = folder.newFile().apply { writeBytes(epub()) }

        assertThat(BookFileOpener().open(file)).isInstanceOf(PekResult.Success::class.java)
        file.delete()
        assertThat(BookFileOpener().open(file)).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `the file is closed with the book, and when opening fails`() = runBlocking<Unit> {
        val good = fileOf(epub())
        val book = (BookFileOpener().open(good) as PekResult.Success).data.publication
        assertThat(good.fileDescriptor.valid()).isTrue()
        book.close()
        assertThat(good.fileDescriptor.valid()).isFalse()

        val bad = fileOf(PICTURE)
        BookFileOpener().open(bad)
        assertThat(bad.fileDescriptor.valid()).isFalse()
    }

    /** Readium keeps the list of files for itself, and only the test looks at it. */
    @OptIn(InternalReadiumApi::class)
    private fun Publication.fileNames(): List<String> = container.entries.map { it.toString() }

    private suspend fun opened(bytes: ByteArray, limits: BookLimits = BookLimits()): Publication {
        val result = BookFileOpener(limits).open(fileOf(bytes))
        assertThat(result).isInstanceOf(PekResult.Success::class.java)
        return (result as PekResult.Success).data.publication
    }

    private fun problemOf(bytes: ByteArray, limits: BookLimits = BookLimits()) = runBlocking {
        (BookFileOpener(limits).open(fileOf(bytes)) as? PekResult.Failure)?.error
    }

    private fun fileOf(bytes: ByteArray): ParcelFileDescriptor {
        val file = folder.newFile().apply { writeBytes(bytes) }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private suspend fun Publication.bytes(path: String): ByteArray =
        checkNotNull(checkNotNull(get(checkNotNull(Url(path)))).read().getOrNull())

    private suspend fun Publication.knownLength(path: String): Int =
        checkNotNull(checkNotNull(get(checkNotNull(Url(path)))).properties().getOrNull()?.archive).entryLength.toInt()

    private suspend fun Publication.text(path: String) = bytes(path).decodeToString()
}

private val PICTURE = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 1, 2, 3)
private val PAGE = page("Second")

private val CONTAINER = """
    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles>
    <rootfile full-path="OPS/b.opf" media-type="application/oebps-package+xml"/></rootfiles></container>
""".trimIndent().toByteArray()

private val BOOK = """
    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="i">
    <metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="i">x</dc:identifier>
    <dc:title>Kitab</dc:title><dc:language>az</dc:language></metadata><manifest>
    <item id="c1" href="c1.xhtml" media-type="application/xhtml+xml"/>
    <item id="c2" href="ə.xhtml" media-type="application/xhtml+xml"/>
    <item id="s" href="s.svg" media-type="image/svg+xml"/>
    <item id="a" href="a.css" media-type="text/css"/>
    <item id="p" href="a.png" media-type="image/png"/>
    <item id="h" href="hidden.png" media-type="image/png"/>
    </manifest><spine><itemref idref="c1"/><itemref idref="c2"/></spine></package>
""".trimIndent().toByteArray()

private fun page(text: String) =
    """<html xmlns="http://www.w3.org/1999/xhtml"><head><title>t</title></head><body><p>$text</p></body></html>"""
        .toByteArray()

private fun epub(vararg more: Pair<String, ByteArray>): ByteArray {
    val spy = page("""<script src="https://spy.test/a.js"></script>""")
    val files = mapOf(
        "META-INF/container.xml" to CONTAINER,
        "OPS/b.opf" to BOOK,
        "OPS/c1.xhtml" to spy,
        "OPS/ə.xhtml" to PAGE,
        "OPS/s.svg" to """<svg xmlns="http://www.w3.org/2000/svg"><script href="https://spy.test"/></svg>"""
            .toByteArray(),
        "OPS/map [2].png" to PICTURE,
        "OPS/a.css" to "p { background: url(https://spy.test) }".toByteArray(),
        "OPS/a.png" to PICTURE,
        "OPS/hidden.png" to spy,
        "OPS/utf16.bin" to spy.decodeToString().toByteArray(Charsets.UTF_16),
    )
    return zipOf(*(files + more).toList().toTypedArray())
}

private fun encryption(algorithm: String) = """
    <encryption xmlns="urn:oasis:names:tc:opendocument:xmlns:container" xmlns:enc="http://www.w3.org/2001/04/xmlenc#">
    <enc:EncryptedData><enc:EncryptionMethod Algorithm="$algorithm"/><enc:CipherData>
    <enc:CipherReference URI="OPS/a.png"/></enc:CipherData></enc:EncryptedData></encryption>
""".trimIndent().toByteArray()
