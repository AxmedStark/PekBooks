package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.util.Base64

/**
 * FB2 is one XML file with the text, the notes and the pictures of a book. It is often broken, so this
 * takes what it can read. The parser never follows entities, so a file can't blow up or read other files.
 * A part deeper than [DEEPEST_PART] moves up, or thousands of "<p>" without an end would crash the app.
 */
internal fun readFb2(bytes: ByteArray): BookText {
    val root = Jsoup.parse(bytes.inputStream(), null, "", Parser.xmlParser().setMaxDepth(DEEPEST_PART)).children()
        .firstOrNull { it.kind == "fictionbook" }
        ?: throw FileProblem(DataError.File.Damaged)
    val parts = Fb2Parts()
    root.childrenOf("body").forEach { body -> parts.addBody(body, isNotes = body.attr("name") in NOTES) }
    if (parts.pages.isEmpty()) throw FileProblem(DataError.File.Damaged)

    val about = root.childrenOf("description").firstOrNull()?.childrenOf("title-info")?.firstOrNull()
    val pictures = root.pictures()
    val converter = Fb2Converter(parts.pages, pictures)
    return BookText(
        title = about?.textOf("book-title").orEmpty(),
        authors = about?.childrenOf("author").orEmpty().map { it.name() }.filter { it.isNotEmpty() },
        language = about?.textOf("lang").orEmpty(),
        pages = parts.pages.map { BookText.Page(it.title, converter.bodyOf(it)) },
        pictures = pictures.values.toList(),
        cover = about?.childrenOf("coverpage")?.firstOrNull()?.childrenOf("image")?.firstOrNull()
            ?.let { pictures[it.link().removePrefix("#")] },
    )
}

/** Without the prefix, which every program chooses for itself. */
internal val Element.kind: String get() = normalName().substringAfterLast(':')

internal fun Element.childrenOf(kind: String): List<Element> = children().filter { it.kind == kind }

/** Usually "l:href" or "xlink:href". */
internal fun Element.link(): String =
    attributes().firstOrNull { it.key.substringAfterLast(':').equals("href", ignoreCase = true) }
        ?.value.orEmpty().trim()

private fun Element.textOf(kind: String): String = childrenOf(kind).firstOrNull()?.text().orEmpty().trim()

private fun Element.name(): String = listOf("first-name", "middle-name", "last-name").map { textOf(it) }
    .filter { it.isNotEmpty() }.joinToString(" ")
    .ifEmpty { textOf("nickname") }

/** By their name in the book. In the files they get a new one, because the old one can be anything. */
private fun Element.pictures(): Map<String, BookText.Picture> = buildMap {
    childrenOf("binary").forEach { binary ->
        val bytes = try {
            Base64.getMimeDecoder().decode(binary.wholeText())
        } catch (_: IllegalArgumentException) {
            // Only this picture is broken.
            ByteArray(0)
        }
        // The book often gives the wrong type, so only the content counts.
        typeOf(bytes)?.let { type -> putIfAbsent(binary.id(), BookText.Picture("picture$size", type, bytes)) }
    }
}

private fun typeOf(bytes: ByteArray): String? {
    val start = String(bytes, 0, minOf(bytes.size, TYPE_BYTES), Charsets.ISO_8859_1)
    return when {
        start.startsWith("\u00FF\u00D8\u00FF") -> "image/jpeg"
        start.startsWith("\u0089PNG") -> "image/png"
        start.startsWith("GIF8") -> "image/gif"
        start.startsWith("RIFF") && start.endsWith("WEBP") -> "image/webp"
        else -> null
    }
}

private const val DEEPEST_PART = 100
private const val TYPE_BYTES = 12
private val NOTES = setOf("notes", "comments", "footnotes")
