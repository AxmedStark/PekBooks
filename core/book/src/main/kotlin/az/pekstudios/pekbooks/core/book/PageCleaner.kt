package az.pekstudios.pekbooks.core.book

import org.jsoup.Jsoup
import org.jsoup.nodes.Attribute
import org.jsoup.nodes.DataNode
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Entities
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser

/**
 * Takes everything out of a book that could run, load something from the internet or leave
 * the book. [RULES_FOR_PAGE] is a second wall for whatever is missed here.
 */
internal object PageCleaner {

    /** A chapter. The result is always XHTML in UTF-8. */
    fun cleanPage(bytes: ByteArray): ByteArray {
        val page = readPage(bytes)
        page.clean()

        val html = page.children().first { it.normalName() == "html" }
        html.attr("xmlns", XHTML)
        val head = html.children().firstOrNull { it.normalName() == "head" } ?: Element("head")
        // First of all, because the rules count only for what comes after them.
        head.remove()
        html.prependChild(head)
        head.prependChild(
            Element("meta")
                .attr("http-equiv", "Content-Security-Policy")
                .attr("content", RULES_FOR_PAGE),
        )
        return ("<!DOCTYPE html>\n" + html.toXml()).toByteArray()
    }

    /** An SVG picture. As a page of its own it can do the same harm as a chapter. */
    fun cleanDrawing(bytes: ByteArray): ByteArray {
        val drawing = bytes.parse(Parser.xmlParser())
        drawing.clean()
        return drawing.children().joinToString("") { it.toXml() }.toByteArray()
    }

    private fun ByteArray.parse(parser: Parser): Document = Jsoup.parse(inputStream(), null, "", parser)

    /**
     * Books are XHTML, where `<a id="x"/>` is a whole element. HTML would put the rest of the
     * chapter inside it. Some books are HTML after all, with a lonely `<br>` or `<p>`.
     */
    private fun readPage(bytes: ByteArray): Document {
        val page = bytes.parse(Parser.xmlParser())
        val isXhtml = page.children().singleOrNull()?.normalName() == "html" &&
            page.allElements.none { it.isUnclosed() }
        return if (isXhtml) page else bytes.parse(Parser.htmlParser())
    }

    private fun Element.isUnclosed(): Boolean = when (normalName()) {
        in NEVER_WITH_CONTENT -> childNodeSize() > 0
        "p" -> parent()?.normalName() == "p"
        else -> false
    }

    private fun Document.clean() {
        val nodes = mutableListOf<Node>()
        traverse { node, _ -> nodes += node }
        nodes.forEach { node ->
            when (node) {
                is Document -> Unit

                is Element -> node.cleanElement()

                is TextNode -> Unit

                is DataNode -> Unit

                // Comments, document types with entities, and instructions such as <?xml-stylesheet?>.
                else -> node.remove()
            }
        }
    }

    private fun Element.cleanElement() {
        val name = normalName().substringAfterLast(':')
        when {
            name in FORBIDDEN -> remove()

            // The size of a page in books with a fixed layout.
            name == "meta" && !attr("name").equals("viewport", ignoreCase = true) -> remove()

            // Its text belongs to the book.
            name == "form" -> unwrap()

            name == "link" && !attr("rel").trim().equals("stylesheet", ignoreCase = true) -> remove()

            else -> {
                attributes().toList().forEach { cleanAttribute(name, it) }
                if (name == "style") {
                    val isData = childNodes().any { it is DataNode }
                    val css = cleanStyle(if (isData) data() else wholeText())
                    empty()
                    appendChild(if (isData) DataNode(css) else TextNode(css))
                }
            }
        }
    }

    private fun Element.cleanAttribute(element: String, attribute: Attribute) {
        val name = attribute.key.lowercase().substringAfterLast(':')
        // Browsers ignore spaces and line breaks inside "java script:".
        val address = attribute.value.filter { it > ' ' }.lowercase()
        when {
            name.startsWith("on") || name in FORBIDDEN_ATTRIBUTES -> removeAttr(attribute.key)
            name in ADDRESSES && !isAllowed(element, address) -> removeAttr(attribute.key)
            name == "href" && element == "a" -> attr(attribute.key, throughReader(safeAddress(attribute.value)))
            name in ADDRESSES -> attr(attribute.key, safeAddress(attribute.value))
            name == "style" || "url(" in address -> attr(attribute.key, cleanStyle(attribute.value))
        }
    }

    private fun isAllowed(element: String, address: String): Boolean = when {
        address.startsWith("//") || address.startsWith("\\") -> false

        SCHEME.find(address) == null -> true

        // The reader asks before it opens one of these in the browser.
        element == "a" -> address.startsWith("https:") || address.startsWith("http:")

        else -> address.startsWith("data:image/")
    }

    private fun Element.toXml(): String {
        val settings = Document.OutputSettings()
            .syntax(Document.OutputSettings.Syntax.xml)
            .escapeMode(Entities.EscapeMode.xhtml)
            .charset(Charsets.UTF_8)
            .prettyPrint(false)
        val document = ownerDocument() ?: Document("").also { it.appendChild(this) }
        document.outputSettings(settings)
        return outerHtml()
    }
}

/**
 * The web view follows a link to a place in the same page by itself: the page stops between two
 * columns, and the reader does not know that the user left. A link that looks like another page
 * goes to Readium, which finds the page without this mark.
 */
private fun throughReader(link: String): String {
    val page = link.substringBefore('#')
    val isToPlace = page != link && '?' !in page && SCHEME.find(page.trim().lowercase()) == null
    return if (isToPlace) "$page?$JUMP#${link.substringAfter('#')}" else link
}

/** Readium's own files are there, and a book gets no file with such a name. */
internal const val READIUM_FOLDER = "readium/"

/**
 * Only the scripts of Readium run, and nothing is loaded from outside of the book. "unsafe-inline"
 * is only for looks: Readium and most books set them inside the page.
 *
 * Readium's address is "readium_assets". Browsers ignore a rule for a name with "_", and Readium
 * would have no scripts and no styles. So its files are allowed by their place, with any address.
 * That alone would let in a file with the same place on the internet: [PageCleaner] removes such
 * links, and the web view of the reader has to block the internet as well.
 */
internal const val RULES_FOR_PAGE = "default-src 'none'; " +
    "script-src https://*/${READIUM_FOLDER}scripts/readium-reflowable.js " +
    "https://*/${READIUM_FOLDER}scripts/readium-fixed.js; " +
    "style-src 'self' https://*/${READIUM_FOLDER}readium-css/ 'unsafe-inline'; " +
    "img-src 'self' data:; " +
    "font-src 'self' https://*/$READIUM_FOLDER data:; " +
    "media-src 'self'; " +
    "base-uri 'none'; form-action 'none'"

private const val JUMP = "jump"

private const val XHTML = "http://www.w3.org/1999/xhtml"

private val NEVER_WITH_CONTENT = setOf("br", "hr", "img", "meta", "link", "input", "col", "area", "wbr", "source")

private val FORBIDDEN = setOf(
    "script", "noscript", "template", "iframe", "frame", "frameset", "object", "embed", "applet", "portal",
    "input", "button", "textarea", "select", "base",
    // Inside SVG these can add a script later, or bring HTML back in.
    "set", "animate", "animatetransform", "animatemotion", "foreignobject", "handler", "listener",
)

private val FORBIDDEN_ATTRIBUTES = setOf("srcset", "srcdoc", "ping", "autoplay", "autofocus", "target", "base")

private val ADDRESSES = setOf(
    "src", "href", "poster", "background", "data", "action", "formaction", "cite", "longdesc", "manifest", "icon",
)

private val SCHEME = Regex("^[a-z][a-z0-9+.-]*:")
