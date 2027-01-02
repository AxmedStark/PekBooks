package az.pekstudios.pekbooks.core.book

import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import org.jsoup.nodes.Element

/** Looks at the first bytes. Other files that are made of text would show their signs instead of a book. */
internal fun isText(start: ByteArray): Boolean {
    val text = start.toText()
    return text.isNotEmpty() && text.none { it < ' ' && it !in SPACES } &&
        OTHER_FILES.none { text.trimStart().startsWith(it, ignoreCase = true) }
}

/** A text file has no title. Its chapters are guessed from lines like "Chapter 1". */
internal fun readText(bytes: ByteArray, alphabet: TextAlphabet? = null): BookText {
    val pages = TextPages()
    paragraphsOf(bytes.toText(alphabet).filter { it in ' '..'\uFFFD' || it in SPACES }).forEach { pages.add(it) }
    if (pages.pages.isEmpty()) throw FileProblem(DataError.File.Damaged)
    return BookText(title = "", authors = emptyList(), language = "", pages = pages.pages)
}

private fun ByteArray.toText(alphabet: TextAlphabet? = null) =
    String(this, alphabet?.let { charset(it.charset) } ?: alphabetOf(this)).removePrefix("\uFEFF")

private class Paragraph(val text: String, val isAfterGap: Boolean, val isHeading: Boolean)

/** A line with something in it. [gap] is the number of empty lines before it. */
private class Line(val text: String, val isIndented: Boolean, val gap: Int)

private fun paragraphsOf(text: String): List<Paragraph> {
    val lines = linesOf(text)
    val edge = edgeOf(lines)
    val paragraphs = mutableListOf<MutableList<Line>>()
    lines.forEachIndexed { index, line ->
        val before = lines.getOrNull(index - 1)
        val goesOn = before != null && edge != null && line.goesOnAfter(before, edge)
        if (goesOn) paragraphs.last() += line else paragraphs += mutableListOf(line)
    }
    return paragraphs.mapIndexed { index, parts ->
        val first = parts.first()
        Paragraph(
            text = parts.joinToString(" ") { it.text },
            isAfterGap = first.gap > 1,
            isHeading = (index == 0 || edge == null || first.gap > 0) && parts.size == 1 && isHeading(first.text),
        )
    }
}

private fun linesOf(text: String): List<Line> = buildList {
    var gap = 0
    text.split(LINE_END).forEach { line ->
        val words = line.trim()
        if (words.isEmpty()) gap++ else add(Line(words, line.startsWith("  ") || line.startsWith("\t"), gap))
        if (words.isNotEmpty()) gap = 0
    }
}

/** A line that stops long before the edge is the end of its paragraph. */
private fun Line.goesOnAfter(before: Line, edge: Int) = gap == 0 && !isIndented && before.text.length > edge * FULL_LINE

/** How long a full line is when all lines were cut at the edge of a page. Null when each line is a paragraph. */
private fun edgeOf(lines: List<Line>): Int? {
    val lengths = lines.map { it.text.length }.sorted()
    val edge = lengths.getOrNull(lengths.size * EDGE_AT / PERCENT) ?: return null
    val fullLines = lengths.count { it > edge * FULL_LINE }
    return edge.takeIf { it in EDGES && fullLines * FULL_LINES_OF > lengths.size }
}

/** Starts a new page for every chapter, and more when it is long. */
private class TextPages {

    private class Page(var title: String?) {
        val body = Element("body")
        var length = 0
    }

    private val list = mutableListOf(Page(title = null))

    val pages: List<BookText.Page>
        get() = list.filter { it.body.childrenSize() > 0 }.map { BookText.Page(it.title, it.body) }

    fun add(paragraph: Paragraph) {
        if (paragraph.isHeading) addHeading(paragraph.text) else addText(paragraph)
    }

    /** A list of chapters has no text in between, so it stays together. */
    private fun addHeading(text: String) {
        if (list.last().length > 0) list += Page(text)
        val page = list.last()
        page.title = page.title ?: text
        page.body.appendElement("h2").text(text)
    }

    private fun addText(paragraph: Paragraph) {
        if (paragraph.isAfterGap && list.last().length > 0) list.last().body.appendElement("div").addClass("space")
        paragraph.text.cut().forEach { part ->
            if (list.last().length >= LONG_PAGE) list += Page(title = null)
            val page = list.last()
            page.body.appendElement("p").text(part)
            page.length += part.length
        }
    }

    /** Some files have the whole book in one line. */
    private fun String.cut(): Sequence<String> = sequence {
        var start = 0
        while (length - start > LONG_PAGE) {
            val space = lastIndexOf(' ', start + LONG_PAGE)
            val limit = start + LONG_PAGE
            // A letter like an emoji takes two places.
            val end = if (space > start) {
                space
            } else if (this@cut[limit - 1].isHighSurrogate()) {
                limit - 1
            } else {
                limit
            }
            yield(substring(start, end))
            start = end
        }
        yield(substring(start))
    }
}

private fun isHeading(line: String): Boolean =
    // Turkish has an i without a dot, and a big one with it. They would not match the small letters.
    line.length <= LONGEST_HEADING && line.replace('İ', 'i').replace('ı', 'i').lowercase().let { text ->
        HEADINGS.any { it.matches(text) }
    }

private const val LONGEST_HEADING = 80
private const val EDGE_AT = 90
private const val PERCENT = 100
private const val FULL_LINE = 0.7
private const val FULL_LINES_OF = 3
private val EDGES = 45..100
private val LINE_END = Regex("\r\n|[\n\r\u000C\u0085\u2028\u2029]")
private val SPACES = setOf('\t', '\n', '\r', '\u000C')
private val OTHER_FILES = listOf("%PDF", "{\\rtf", "<!DOCTYPE", "<html", "<?xml")

private const val NUMBER = "(\\d{1,3}|[ivxlc]{1,8})(-\\p{L}{1,3})?"
private const val COUNT = "(one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|thirteen|fourteen|fifteen|" +
    "sixteen|seventeen|eighteen|nineteen|twenty|first|second|third|" +
    "(перв|втор|трет|четв[её]рт|пят|шест|седьм|восьм|девят|\\p{L}*десят|\\p{L}+надцат|двадцат)\\p{L}{2}|" +
    "\\p{L}+nc[iuü])"
private const val END = "(\\s*|\\s*[.:,–—-].*)"
private val HEADINGS = listOf(
    "(chapter|part|book|глава|часть|книга|bölüm|kisim|fəsil|hissə) ($NUMBER\\b.*|$COUNT$END)",
    "($NUMBER[.)]?|$COUNT) (глава|часть|bölüm|kisim|fəsil|hissə)$END",
    "(prologue|epilogue|introduction|foreword|preface|afterword|пролог|эпилог|предисловие|послесловие|" +
        "prolog|epilog|proloq|epiloq|önsöz|sonsöz)[.:]?",
).map { Regex(it) }
