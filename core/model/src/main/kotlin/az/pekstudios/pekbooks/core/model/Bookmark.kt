package az.pekstudios.pekbooks.core.model

/** A page that the user marked. */
data class Bookmark(
    /** Only the reader understands it, like the one of a [ReadingPlace]. A book has it only once. */
    val position: String,
    /** The chapter, if the book names it. */
    val title: String?,
    /** From 0 to 1. */
    val progress: Double,
)
