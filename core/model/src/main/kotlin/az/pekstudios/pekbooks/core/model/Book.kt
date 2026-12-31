package az.pekstudios.pekbooks.core.model

import java.io.File

/** A book in "My books". */
data class Book(
    val id: BookId,
    val title: String,
    /** Null when the file does not say it. */
    val author: String? = null,
    /** How far it is read, from 0 to 1. Null when that is not known. */
    val progress: Double? = null,
    /** A small picture. Null when the book has none. */
    val cover: File? = null,
)
