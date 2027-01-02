package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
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
class TextBookTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a text file opens with its chapters`() = runBlocking<Unit> {
        val book =
            opened("Hello\n\nChapter 1\n\nOne < two & three\n\nChapter 2. The <b>duck</b>\n\nQuack".toByteArray())

        assertThat(book.tableOfContents.map { it.title })
            .containsExactly("Chapter 1", "Chapter 2. The <b>duck</b>").inOrder()
        assertThat(book.readingOrder).hasSize(3)
        val page = checkNotNull(book.get(checkNotNull(Url(pageName(1))))?.read()?.getOrNull()).decodeToString()
        assertThat(page).contains("<h2>Chapter 1</h2><p>One &lt; two &amp; three</p>")
    }

    @Test
    fun `it finds the alphabet by itself`() {
        val russian = "Глава первая\n\nЖил-был старый утёнок, и он очень любил читать книги о море."
        listOf("windows-1251", "KOI8-R", "IBM866", "UTF-8", "UTF-16", "UTF-16LE", "UTF-16BE").forEach {
            assertThat(textOf(russian.toByteArray(charset(it)))).isEqualTo(russian.replace("\n", ""))
        }

        val turkish = "Küçük ördek ağaçların altında şarkı söylüyordu. İyi geceler!"
        listOf("windows-1254", "UTF-8").forEach {
            assertThat(textOf(turkish.toByteArray(charset(it)))).isEqualTo(turkish)
        }
    }

    @Test
    fun `the sign at the start and one broken letter do no harm`() {
        val bytes = "\uFEFF${"Утка ".repeat(20)}".toByteArray()

        assertThat(textOf(bytes)).startsWith("Утка")
        assertThat(textOf(bytes.copyOf(bytes.size - 2))).startsWith("Утка Утка")
    }

    @Test
    fun `every line is a paragraph when the lines are long`() {
        val long = "word ".repeat(40).trim()

        assertThat(paragraphsOf("$long\r\n$long\rshort\n\n\n\nlast")).containsExactly(long, long, "short", "", "last")
            .inOrder()
    }

    /** Files of Project Gutenberg look like this. */
    @Test
    fun `lines that were cut at the edge of the page come together again`() {
        val line = "The old duck went down to the water and looked at the boats for a"
        val text = "$line\n$line\nlong time.\n\n    $line\nwhile.\n- Who is there?\n- Me.\n\n$line\n$line\n$line"

        assertThat(paragraphsOf(text)).containsExactly(
            "$line $line long time.",
            "$line while.",
            "- Who is there?",
            "- Me.",
            "$line $line $line",
        ).inOrder()
    }

    @Test
    fun `it knows chapters in the languages of the users`() {
        val headings = listOf(
            "CHAPTER IV", "Chapter One", "Part 2", "Prologue", "Глава 1. Утка", "ЧАСТЬ ВТОРАЯ", "Эпилог", "Bölüm 3",
            "3. Bölüm", "Birinci fəsil", "II FƏSİL", "Hissə 1",
        )
        val text = headings.joinToString("\n\n") { "$it\n\ntext" }

        assertThat(readText(text.toByteArray()).pages.map { it.title }).containsExactlyElementsIn(headings).inOrder()
    }

    @Test
    fun `a sentence is no chapter`() {
        val sentences = listOf(
            "Part of the duck was wet.",
            "Часть утки была мокрой.",
            "Chapters are long",
            "Chapter 1 was so long that nobody in the whole world could ever read it up to the end of it all",
        )

        assertThat(readText(sentences.joinToString("\n\n").toByteArray()).pages.map { it.title }).containsExactly(null)
    }

    @Test
    fun `a list of chapters stays on one page`() {
        val pages = readText("Chapter 1\n\nChapter 2\n\nChapter 1\n\ntext\n\nChapter 2\n\ntext".toByteArray()).pages

        assertThat(pages.map { it.title }).containsExactly("Chapter 1", "Chapter 2").inOrder()
    }

    @Test
    fun `a long text is cut into pages, even without any line`() {
        val words = "duck ".repeat(LONG_PAGE)
        val oneWord = "🦆".repeat(LONG_PAGE)

        listOf(words, oneWord).forEach { text ->
            val pages = readText(text.toByteArray()).pages
            assertThat(pages.size).isAtLeast(2)
            pages.forEach { assertThat(it.body.wholeText().length).isAtMost(2 * LONG_PAGE) }
            assertThat(pages.joinToString("") { it.body.wholeText() }.count { it == '\uFFFD' }).isEqualTo(0)
            assertThat(pages.sumOf { it.body.wholeText().count { c -> !c.isWhitespace() } })
                .isEqualTo(text.count { !it.isWhitespace() })
        }
    }

    /** They would break the page. */
    @Test
    fun `signs that nobody can see are left out`() {
        assertThat(textOf("du\u0008ck\u001A \uFFFEquack".toByteArray())).isEqualTo("duck quack")
    }

    @Test
    fun `other files are no text`() {
        val texts =
            listOf("%PDF-1.4\ntext", "{\\rtf1 text}", " <!DOCTYPE html><p>a", "<html>", "<?xml version='1.0'?>", "")
        val others = texts.map { it.toByteArray() } + byteArrayOf(-119, 80, 78, 71, 0, 0, 1) + "a\u0000b".toByteArray()

        others.forEach { assertThat(problemOf(it)).isEqualTo(DataError.File.Unsupported) }
    }

    @Test
    fun `a file with only spaces is broken, and one that is too large does not open`() {
        assertThat(problemOf(" \n ".toByteArray())).isEqualTo(DataError.File.Damaged)
        assertThat(problemOf("a duck".toByteArray(), BookLimits(textBytes = 5))).isEqualTo(DataError.File.TooLarge)
    }

    private fun textOf(bytes: ByteArray) = paragraphsOf(bytes).joinToString("")

    private fun paragraphsOf(text: String) = paragraphsOf(text.toByteArray())

    private fun paragraphsOf(bytes: ByteArray): List<String> =
        readText(bytes).pages.flatMap { page -> page.body.children().map { it.wholeText() } }

    private suspend fun open(bytes: ByteArray, limits: BookLimits): PekResult<BookFile.Text> =
        BookFileOpener(limits).open(folder.newFile().apply { writeBytes(bytes) })

    private suspend fun opened(bytes: ByteArray): Publication =
        (open(bytes, BookLimits()) as PekResult.Success).data.publication

    private fun problemOf(bytes: ByteArray, limits: BookLimits = BookLimits()) =
        runBlocking { (open(bytes, limits) as? PekResult.Failure)?.error }
}
