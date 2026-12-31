package az.pekstudios.pekbooks.core.book

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** Writes the pieces of an FB2 as XHTML. What it doesn't know keeps its text and loses its form. */
internal class Fb2Converter(pages: List<Fb2Parts.Page>, private val pictures: Map<String, BookText.Picture>) {

    private class Place(val page: Int, val name: String)

    /** Where links lead to. The places get new names, because the old ones can be anything. */
    private val places: Map<String, Place> = buildMap {
        pages.forEachIndexed { index, page ->
            page.blocks.forEach { block ->
                val marked = if (block.kind == "section") listOf(block) else block.allElements
                marked.filter { it.id().isNotEmpty() }.forEach { putIfAbsent(it.id(), Place(index, "place$size")) }
            }
        }
    }

    fun bodyOf(page: Fb2Parts.Page): Element {
        val body = Element("body")
        page.blocks.forEach { block ->
            val nodes = if (block.kind == "section") listOf(Element("div").at(block)) else convert(block)
            body.appendChildren(nodes)
        }
        return body
    }

    private fun convert(element: Element): List<Node> = when (val kind = element.kind) {
        "a" -> listOf(element.asLink())

        "image" -> listOfNotNull(element.asPicture())

        "empty-line" -> listOf(Element("div").addClass("space"))

        "table" -> listOf(element.into(Element("table")))

        "td", "th" -> listOf(element.into(Element(kind)).withSizeOf(element))

        else -> when (val form = FORMS[kind]) {
            null -> element.content()
            else -> listOf(element.into(Element(form.name).apply { form.look?.let { addClass(it) } }))
        }
    }

    private fun Element.content(): List<Node> = childNodes().flatMap { node ->
        when (node) {
            is Element -> convert(node)
            is TextNode -> listOf(TextNode(node.wholeText))
            else -> emptyList()
        }
    }

    private fun Element.into(target: Element): Element = target.at(this).appendChildren(content())

    private fun Element.at(source: Element): Element = apply { places[source.id()]?.let { attr("id", it.name) } }

    /** A link to nowhere stays as text. */
    private fun Element.asLink(): Element {
        val link = link()
        val place = places[link.removePrefix("#")].takeIf { link.startsWith("#") }
        val address = when {
            place != null -> "${pageName(place.page)}#${place.name}"
            else -> link.takeIf { it.startsWith("http") }
        }
        val target = if (address != null) Element("a").attr("href", address) else Element("span")
        return into(target)
    }

    private fun Element.asPicture(): Element? {
        val picture = pictures[link().removePrefix("#")] ?: return null
        val image = Element("img").attr("src", picture.name).attr("alt", attr("alt"))
        val isInText = parent()?.kind in TEXT
        return if (isInText) image.at(this) else Element("div").addClass("picture").at(this).appendChild(image)
    }

    private fun Element.withSizeOf(cell: Element): Element = apply {
        listOf("colspan", "rowspan").forEach { name ->
            cell.attr(name).toIntOrNull()?.takeIf { it in 1..MOST_CELLS }?.let { attr(name, it.toString()) }
        }
    }

    private class Form(val name: String, val look: String? = null)

    private companion object {
        const val MOST_CELLS = 100

        val TEXT = setOf("p", "v", "subtitle", "a", "emphasis", "strong", "style", "td", "th", "text-author")

        val FORMS = mapOf(
            "p" to Form("p"),
            "title" to Form("h2"),
            "subtitle" to Form("h3"),
            "epigraph" to Form("blockquote"),
            "cite" to Form("blockquote"),
            "annotation" to Form("blockquote"),
            "text-author" to Form("p", "author"),
            "date" to Form("p", "author"),
            "poem" to Form("div", "poem"),
            "stanza" to Form("div", "verse"),
            "v" to Form("p", "line"),
            "emphasis" to Form("em"),
            "strong" to Form("strong"),
            "strikethrough" to Form("s"),
            "sub" to Form("sub"),
            "sup" to Form("sup"),
            "code" to Form("code"),
            "tr" to Form("tr"),
        )
    }
}
