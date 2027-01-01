package az.pekstudios.pekbooks.feature.reader

import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.model.Bookmark
import org.json.JSONException
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator
import kotlin.math.abs

/** The part of a chapter that is surely less than a page. */
private const val SAME_PAGE = 0.0001

/** The marked pages of the open book, and what the user can do with them. */
internal data class PageBookmarks(
    val all: List<Bookmark> = emptyList(),
    val isPageMarked: Boolean = false,
    /** Null while the reader does not know the page yet. */
    val onToggle: (() -> Unit)? = null,
    val onRemove: (Bookmark) -> Unit = {},
)

/** The page that is open now. Null while the reader does not know it yet. */
internal fun ReaderUiState.currentBookmark(): Bookmark? = when (book) {
    is BookFile.Text -> place?.let {
        Bookmark(it.toJSON().toString(), it.title, progress = it.locations.totalProgression ?: 0.0)
    }

    is BookFile.Pdf -> Bookmark("$page", title = null, progress = (page + 1.0) / book.pages.pageCount)

    null -> null
}

/** Readium can tell the same place a little differently the next time. */
internal fun Bookmark.isSamePageAs(other: Bookmark): Boolean =
    position == other.position || toLocator()?.let { it.isSamePageAs(other.toLocator()) } ?: false

private fun Locator.isSamePageAs(other: Locator?): Boolean =
    href == other?.href && abs(partOfChapter - other.partOfChapter) < SAME_PAGE

private val Locator.partOfChapter: Double get() = locations.progression ?: 0.0

/** Null for a page of a PDF, and for a place that another version of the app wrote differently. */
internal fun Bookmark.toLocator(): Locator? = position.toLocator()

/** Null for a place in a text. */
internal fun Bookmark.toPage(): Int? = position.toIntOrNull()

internal fun String.toLocator(): Locator? = try {
    Locator.fromJSON(JSONObject(this))
} catch (_: JSONException) {
    null
}
