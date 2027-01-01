package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.common.PekResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookSearchTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `places are found in every chapter, in the order of the book`() {
        val found = find("duck", chapters = listOf("A duck and a duck.", "No bird here.", "The last duck."))

        assertThat(found.map { it.title }).containsExactly("Part 1", "Part 1", "Part 3").inOrder()
        assertThat(found.map { it.text.highlight }.toSet()).containsExactly("duck")
        assertThat(found.last().text.before).contains("The last ")
        val progress = found.map { checkNotNull(it.locations.totalProgression) }
        assertThat(progress).isInOrder()
        assertThat(progress.last()).isGreaterThan(0.5)
    }

    @Test
    fun `small and capital letters are the same`() {
        assertThat(find("SPACE duck", listOf("The Space Duck flew."))).hasSize(1)
        assertThat(find("космос", listOf("Космос ждёт."))).hasSize(1)
    }

    /** Azerbaijani has two letters for i, with and without the dot. */
    @Test
    fun `azerbaijani words are found`() {
        assertThat(find("işıq", listOf("İşıq yandı. Bu işıq idi."))).hasSize(2)
        assertThat(find("gecə", listOf("Gecə uzun idi."))).hasSize(1)
    }

    @Test
    fun `words on both sides of a mark or a new line are found together`() {
        assertThat(find("space duck", listOf("The <i>space</i>\n  duck flew."))).hasSize(1)
    }

    @Test
    fun `signs are only signs`() {
        assertThat(find("d.ck", listOf("A duck."))).isEmpty()
        assertThat(find("(duck)", listOf("A (duck)."))).hasSize(1)
    }

    @Test
    fun `nothing is found for no text`() {
        assertThat(find("", listOf("A duck."))).isEmpty()
        assertThat(find("  ", listOf("A  duck."))).isEmpty()
        assertThat(find("cat", listOf("A duck."))).isEmpty()
    }

    @Test
    fun `spaces around the text do not count`() {
        assertThat(find(" duck ", listOf("A duck."))).hasSize(1)
    }

    /** No stack may grow with every chapter that has nothing. */
    @Test
    fun `a book with thousands of chapters is searched to the end`() {
        assertThat(find("duck", List(2_000) { "No bird." } + "A duck.")).hasSize(1)
    }

    @Test
    fun `the first places do not wait for the rest`() = runBlocking<Unit> {
        withBook(listOf("A duck.", "Another duck.")) { assertThat(it.find("duck").first()).hasSize(1) }
    }

    private fun find(text: String, chapters: List<String>): List<Locator> = runBlocking {
        var found = emptyList<Locator>()
        withBook(chapters) { found = it.find(text).toList().flatten() }
        found
    }

    private suspend fun withBook(chapters: List<String>, use: suspend (Publication) -> Unit) {
        val text = chapters.mapIndexed { index, text ->
            "<section><title><p>Part ${index + 1}</p></title><p>$text</p></section>"
        }.joinToString("")
        val fb2 = """<?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0">
            <description><title-info><book-title>Kitab</book-title></title-info></description>
            <body>${text.replace("<i>", "<emphasis>").replace("</i>", "</emphasis>")}</body></FictionBook>"""
        val file = folder.newFile().apply { writeText(fb2) }
        val book = (BookFileOpener().open(file) as PekResult.Success).data.publication
        try {
            use(book)
        } finally {
            book.close()
        }
    }
}
