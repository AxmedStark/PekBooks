package az.pekstudios.pekbooks.core.model

/** A book that exists somewhere, not a file on this phone. All its editions are one book. */
data class CatalogBook(
    val id: CatalogBookId,
    val title: String,
    val authors: List<String> = emptyList(),
    /** When it first came out. */
    val year: Int? = null,
    /** The address of a picture on the internet. */
    val cover: String? = null,
)

/** As Open Library calls it, for example "OL27482W". */
@JvmInline
value class CatalogBookId(val key: String)

/** A part of what was found. */
data class CatalogPage(val books: List<CatalogBook> = emptyList(), val hasMore: Boolean = false)
