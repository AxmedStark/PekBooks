package az.pekstudios.pekbooks.core.model

data class ReadingPlace(
    /** Only the reader understands it. It uses it to find the same words again, also with another text size. */
    val position: String,
    /** From 0 to 1, or null while the reader does not know it yet. */
    val progress: Double?,
)
