package az.pekstudios.pekbooks.core.book

import org.jsoup.nodes.Element

/** Signs in one page. The web view takes seconds to show a chapter that is much longer. */
internal const val LONG_PAGE = 100_000

/** Cuts the book into pages for the web view: a new one for every chapter, and more when it is long. */
internal class Fb2Parts {

    class Page(var title: String?) {
        /** Pieces of the book. A section itself is in here too when others link to it, but only as a place. */
        val blocks = mutableListOf<Element>()

        /** A picture counts too. Without anything to see it stays at zero. */
        var length = 0
    }

    private val _pages = mutableListOf<Page>()
    val pages: List<Page> get() = _pages

    /** Hundreds of notes stay together. Alone on a page each, nobody could look through them. */
    fun addBody(body: Element, isNotes: Boolean) {
        _pages += Page(body.heading())
        addBlocks(body, isNotes)
        if (_pages.last().length == 0) _pages.removeAt(_pages.lastIndex)
    }

    private fun addSection(section: Element, isNote: Boolean) {
        val heading = section.heading()
        if (heading != null && !isNote) {
            val page = _pages.last()
            if (page.length > 0) _pages += Page(heading) else page.title = page.title ?: heading
        }
        if (section.id().isNotEmpty()) _pages.last().blocks.add(section)
        addBlocks(section, isNote)
    }

    private fun addBlocks(parent: Element, isNote: Boolean) = parent.children().forEach { child ->
        if (child.kind == "section") addSection(child, isNote) else add(child)
    }

    private fun add(block: Element) {
        if (_pages.last().length > LONG_PAGE) _pages += Page(title = null)
        val page = _pages.last()
        page.blocks.add(block)
        page.length += maxOf(1, block.wholeText().length)
    }

    private fun Element.heading(): String? =
        childrenOf("title").firstOrNull()?.children()?.joinToString(" ") { it.text() }?.trim()?.ifEmpty { null }
}
