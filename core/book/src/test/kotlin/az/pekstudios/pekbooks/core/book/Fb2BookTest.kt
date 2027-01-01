package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.zipOf
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Fb2BookTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `an FB2 opens with its title, author and chapters`() = runBlocking<Unit> {
        val book = opened(fb2("<section><title><p>One</p></title><p>First</p></section>$SECOND").toByteArray())

        assertThat(book.metadata.title).isEqualTo("Книга & сын")
        assertThat(book.metadata.authors.map { it.name }).containsExactly("Лев Толстой")
        assertThat(book.metadata.languages).containsExactly("ru")
        assertThat(book.tableOfContents.map { it.title }).containsExactly("One", "Two").inOrder()
        assertThat(book.page(0)).contains("<h2><p>One</p></h2><p>First</p>")
        assertThat(book.page(0)).contains(RULES_FOR_PAGE)
        assertThat(book.page(1)).contains("Second")
    }

    @Test
    fun `other alphabets and a zip are fine`() = runBlocking<Unit> {
        val russian = fb2(SECOND).replace("utf-8", "windows-1251").toByteArray(charset("windows-1251"))
        val wide = fb2(SECOND).replace("utf-8", "utf-16").toByteArray(Charsets.UTF_16)

        listOf(russian, wide, zipOf("Книга.fb2" to russian)).forEach {
            assertThat(opened(it).metadata.title).isEqualTo("Книга & сын")
        }
    }

    @Test
    fun `text keeps its form, and unknown parts keep their text`() = runBlocking<Unit> {
        val book = opened(
            fb2(
                "<section><p><emphasis>a</emphasis><strong>b</strong><new>c</new></p><poem><stanza><v>d</v></stanza>" +
                    "</poem><table><tr><td colspan=\"2\" onclick=\"x()\">e</td></tr></table></section>",
            ).toByteArray(),
        )

        assertThat(book.page(0)).contains("<p><em>a</em><strong>b</strong>c</p>")
        assertThat(book.page(0)).contains("""<p class="line">d</p>""")
        assertThat(book.page(0)).contains("""<td colspan="2">e</td>""")
    }

    @Test
    fun `links lead to the notes, and links to nowhere are only text`() = runBlocking<Unit> {
        val book = opened(
            fb2(
                """<section><p><a l:href="#n 1">1</a><a l:href="#no">2</a><a l:href="file:///x">3</a></p></section>""",
                """<body name="notes"><section id="n 1"><title><p>1</p></title><p>Note</p></section>""" +
                    "<section><title><p>2</p></title><p>Other</p></section></body>",
            ).toByteArray(),
        )

        assertThat(book.page(0)).contains("""<a href="1.xhtml?jump#place0">1</a><span>2</span><span>3</span>""")
        assertThat(book.page(1)).contains("""<div id="place0">""")
        // All notes are on one page.
        assertThat(book.page(1)).contains("Other")
        assertThat(book.readingOrder).hasSize(2)
    }

    @Test
    fun `pictures are shown, and what only pretends to be one is not`() = runBlocking<Unit> {
        val book = opened(
            fb2(
                """<section><image l:href="#a.png"/><image l:href="#bad"/>""" +
                    """<image l:href="https://spy.test/a"/></section>""",
                """<binary id="a.png" content-type="text/html">iVBORw0KGgo=</binary>""" +
                    """<binary id="bad" content-type="image/png">PHNjcmlwdD4=</binary>""",
            ).toByteArray(),
        )

        assertThat(book.page(0)).contains("""<div class="picture"><img src="picture0" alt=""""")
        assertThat(book.page(0).split("<img")).hasSize(2)
        assertThat(book.get(checkNotNull(Url("picture0")))?.read()?.getOrNull()?.size).isEqualTo(8)
    }

    @Test
    fun `a long chapter is cut into pages, and only the first is in the contents`() = runBlocking<Unit> {
        val paragraph = "<p>${"a".repeat(LONG_PAGE / 2)}</p>"
        val book = opened(fb2("<section><title><p>Long</p></title>${paragraph.repeat(4)}</section>").toByteArray())

        assertThat(book.readingOrder).hasSize(2)
        assertThat(book.tableOfContents.map { it.title }).containsExactly("Long")
    }

    @Test
    fun `parts without a title stay together`() = runBlocking<Unit> {
        val book = opened(fb2("<section><p>a</p></section><section><p>b</p></section>").toByteArray())

        assertThat(book.readingOrder).hasSize(1)
    }

    /** One of these grows to gigabytes, the other reads a file of the phone. */
    @Test
    fun `entities are not followed`() = runBlocking<Unit> {
        val types = """<!DOCTYPE x [<!ENTITY a "spy"><!ENTITY b "&a;&a;"><!ENTITY f SYSTEM "file:///etc/hosts">]>"""
        val text = fb2("<section><p>text &b; &f;</p></section>").replace("?><Fic", "?>$types<Fic")

        val page = opened(text.toByteArray()).page(0)

        assertThat(page).contains("text")
        assertThat(page).doesNotContain("spy")
        assertThat(page).doesNotContain("localhost")
    }

    /** A phone has much less room for this than a computer, so the test gets little too. */
    @Test
    fun `parts inside of parts without an end do not crash`() {
        listOf("emphasis", "section", "cite").forEach { part ->
            val deep = "<$part>".repeat(DEEP) + "<p>text</p>" + "</$part>".repeat(DEEP)
            var book: Result<BookText>? = null

            val file = fb2("<section>$deep</section>").toByteArray()
            Thread(null, { book = runCatching { readFb2(file) } }, "small", SMALL_STACK).apply { start() }.join()

            val pages = checkNotNull(book).getOrThrow().pages
            assertThat(pages.joinToString { it.body.wholeText() }).contains("text")
        }
    }

    @Test
    fun `a book without its end shows what is there`() = runBlocking<Unit> {
        val text = fb2(SECOND)

        assertThat(opened(text.substringBefore("cond</p>").toByteArray()).page(0)).contains("Se")
    }

    @Test
    fun `a book without text is broken, and one that is too large does not open`() {
        assertThat(problemOf(fb2("").toByteArray())).isEqualTo(DataError.File.Damaged)
        assertThat(problemOf(fb2(SECOND).toByteArray(), BookLimits(fileBytes = 100))).isEqualTo(DataError.File.TooLarge)
        assertThat(problemOf(zipOf("a.fb2" to fb2(SECOND).toByteArray()), BookLimits(fileBytes = 100)))
            .isEqualTo(DataError.File.TooLarge)
    }

    private suspend fun open(bytes: ByteArray, limits: BookLimits): PekResult<BookFile.Text> =
        BookFileOpener(limits).open(folder.newFile().apply { writeBytes(bytes) })

    private suspend fun opened(bytes: ByteArray): Publication {
        val result = open(bytes, BookLimits())
        assertThat(result).isInstanceOf(PekResult.Success::class.java)
        return (result as PekResult.Success).data.publication
    }

    private fun problemOf(bytes: ByteArray, limits: BookLimits = BookLimits()) =
        runBlocking { (open(bytes, limits) as? PekResult.Failure)?.error }

    private suspend fun Publication.page(index: Int): String =
        checkNotNull(get(checkNotNull(Url(pageName(index))))?.read()?.getOrNull()).decodeToString()
}

private const val SMALL_STACK = 256L * 1024
private const val SECOND = "<section><title><p>Two</p></title><p>Second</p></section>"

private fun fb2(sections: String, more: String = "") =
    """<?xml version="1.0" encoding="utf-8"?><FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0" """ +
        """xmlns:l="http://www.w3.org/1999/xlink"><description><title-info>""" +
        "<author><first-name>Лев</first-name>" +
        "<last-name>Толстой</last-name></author><book-title>Книга &amp; сын</book-title><lang>ru</lang></title-info>" +
        "</description><body>$sections</body>$more</FictionBook>"
