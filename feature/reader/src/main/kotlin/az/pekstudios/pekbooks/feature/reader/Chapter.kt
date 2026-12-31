package az.pekstudios.pekbooks.feature.reader

import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Publication

internal data class Chapter(
    val title: String,
    /** 0 for a chapter, 1 for a part of it, and so on. */
    val depth: Int,
    val link: Link,
)

/** The contents list of the book as one flat list. Empty when the book has none, or gives no titles. */
internal fun Publication.chapters(): List<Chapter> = tableOfContents.flatMap { it.chapters(depth = 0) }

private fun Link.chapters(depth: Int): List<Chapter> {
    val name = title?.trim().orEmpty()
    return listOf(Chapter(name, depth, this)).filter { name.isNotEmpty() } + children.flatMap { it.chapters(depth + 1) }
}
