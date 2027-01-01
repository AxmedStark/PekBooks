@file:OptIn(InternalReadiumApi::class)

package az.pekstudios.pekbooks.core.book

import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Entities
import org.readium.r2.shared.InternalReadiumApi
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.data.Container
import org.readium.r2.shared.util.resource.InMemoryResource
import org.readium.r2.shared.util.resource.Resource

/** A book that is no EPUB, taken apart. [toFiles] makes an EPUB of it, so there is only one reader for all. */
internal class BookText(
    val title: String,
    val authors: List<String>,
    /** Empty when the book doesn't say. */
    val language: String,
    val pages: List<Page>,
    val pictures: List<Picture> = emptyList(),
    /** One of the [pictures]. */
    val cover: Picture? = null,
) {
    /** [title] is for the contents list. A page without one is not in it. */
    class Page(val title: String?, val body: Element)

    class Picture(val name: String, val type: String, val bytes: ByteArray)
}

/** Only in memory. Nothing is written to the storage. */
internal class MemoryFiles(files: Map<String, ByteArray>) : Container<Resource> {

    private val files = files.mapKeys { (name, _) -> checkNotNull(Url(name)) }

    override val entries: Set<Url> get() = files.keys

    override fun get(url: Url): Resource? {
        val bytes = files[url.removeFragment().removeQuery()] ?: return null
        return InMemoryResource(sourceUrl = null, properties = lengthOf(bytes.size.toLong())) { Try.success(bytes) }
    }

    override fun close() = Unit
}

internal fun pageName(index: Int) = "$index.xhtml"

internal fun BookText.toFiles() = MemoryFiles(
    buildMap {
        put("META-INF/container.xml", CONTAINER_FILE.toByteArray())
        put("book.opf", list().toByteArray())
        put("contents.xhtml", page(contents(), language).toByteArray())
        put("look.css", LOOK.toByteArray())
        pages.forEachIndexed { index, page -> put(pageName(index), page(page.body.toXml(), language).toByteArray()) }
        pictures.forEach { put(it.name, it.bytes) }
    },
)

private fun BookText.list(): String {
    val creators = authors.joinToString("") { "<dc:creator>${it.escaped()}</dc:creator>" }
    val languages = if (language.isEmpty()) "" else "<dc:language>${language.escaped()}</dc:language>"
    val pageItems = pages.indices.joinToString("") {
        """<item id="p$it" href="${pageName(it)}" media-type="application/xhtml+xml"/>"""
    }
    val pictureItems = pictures.withIndex().joinToString("") { (index, picture) ->
        val isCover = if (picture === cover) """ properties="cover-image"""" else ""
        """<item id="i$index" href="${picture.name}" media-type="${picture.type}"$isCover/>"""
    }
    return """<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">""" +
        """<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="id">book</dc:identifier>""" +
        "<dc:title>${title.escaped()}</dc:title>$creators$languages</metadata><manifest>" +
        """<item id="n" href="contents.xhtml" media-type="application/xhtml+xml" properties="nav"/>""" +
        """<item id="l" href="look.css" media-type="text/css"/>$pageItems$pictureItems</manifest>""" +
        "<spine>${pages.indices.joinToString("") { """<itemref idref="p$it"/>""" }}</spine></package>"
}

private fun BookText.contents(): String {
    val chapters = pages.withIndex().filter { it.value.title != null }.joinToString("") { (index, page) ->
        """<li><a href="${pageName(index)}">${page.title.orEmpty().escaped()}</a></li>"""
    }
    return """<body><nav epub:type="toc"><ol>$chapters</ol></nav></body>"""
}

private fun page(body: String, language: String) =
    """<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" """ +
        """lang="${language.escaped()}"><head><title></title><link rel="stylesheet" href="look.css"/></head>""" +
        "$body</html>"

private fun String.escaped(): String = Entities.escape(filter { it >= ' ' }, xmlSettings())

private fun Element.toXml(): String {
    // The settings of an element are those of its document.
    val document = Document("")
    document.outputSettings(xmlSettings())
    document.appendChild(this)
    return outerHtml()
}

private fun xmlSettings(): Document.OutputSettings = Document.OutputSettings()
    .syntax(Document.OutputSettings.Syntax.xml)
    .escapeMode(Entities.EscapeMode.xhtml)
    .charset(Charsets.UTF_8)
    .prettyPrint(false)

private const val CONTAINER_FILE =
    """<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles>""" +
        """<rootfile full-path="book.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""

private const val LOOK = """
h1, h2, h3 { text-align: center; }
p { margin: 0; text-indent: 1.5em; }
h1 p, h2 p, h3 p, .line, .author { text-indent: 0; }
blockquote, .poem { margin: 1em 0 1em 2em; }
.verse, .space { margin-bottom: 1em; }
.author { text-align: right; font-style: italic; }
img { max-width: 100%; }
.picture { text-align: center; margin: 1em 0; }
"""
