package az.pekstudios.pekbooks.core.testing

import az.pekstudios.platform.testing.zipOf

/** An EPUB with two chapters, "One" and "Two", and maybe a [cover]. Made here, so that no real book has to be in the repo. */
fun epubWith(title: String, author: String = "", cover: ByteArray? = null): ByteArray = zipOf(
    "META-INF/container.xml" to
        """
        <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
        <rootfiles><rootfile full-path="book.opf" media-type="application/oebps-package+xml"/></rootfiles></container>
        """.trimIndent().toByteArray(),
    "book.opf" to
        """
        <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">
        <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
        <dc:identifier id="id">test</dc:identifier><dc:title>$title</dc:title><dc:creator>$author</dc:creator>
        <dc:language>en</dc:language></metadata>
        <manifest>
        <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
        <item id="one" href="1.xhtml" media-type="application/xhtml+xml"/>
        <item id="two" href="2.xhtml" media-type="application/xhtml+xml"/>
        ${if (cover != null) COVER_ITEM else ""}
        </manifest>
        <spine><itemref idref="one"/><itemref idref="two"/></spine></package>
        """.trimIndent().toByteArray(),
    "nav.xhtml" to page(
        """<nav epub:type="toc"><ol><li><a href="1.xhtml">One</a></li><li><a href="2.xhtml">Two</a></li></ol></nav>""",
    ),
    "1.xhtml" to page("<h1>One</h1><p>It begins.</p>"),
    "2.xhtml" to page("<h1>Two</h1><p>It ends.</p>"),
    // Without a cover nothing points to it.
    "cover.png" to (cover ?: ByteArray(0)),
)

private const val COVER_ITEM =
    """<item id="cover" href="cover.png" media-type="image/png" properties="cover-image"/>"""

private fun page(body: String): ByteArray =
    """
    <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
    <head><title>t</title></head><body>$body</body></html>
    """.trimIndent().toByteArray()
