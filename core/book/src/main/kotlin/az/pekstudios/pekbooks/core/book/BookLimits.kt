package az.pekstudios.pekbooks.core.book

/**
 * What a book may ask of the phone. Books come from anywhere, and a small file can unpack to
 * something huge. Real books stay far below these numbers.
 */
internal data class BookLimits(
    val files: Int = 20_000,
    /** One picture, font or sound inside the book, unpacked. */
    val fileBytes: Long = 64L * 1024 * 1024,
    /** One chapter. Cleaning it takes many times its size in memory. */
    val pageBytes: Int = 8 * 1024 * 1024,
    /** A book of only text. The longest novels have less than half of it. */
    val textBytes: Long = 16L * 1024 * 1024,
    /** How long the whole book may say it is. For each KB of it there is one step of the progress. */
    val countedBytes: Long = 64L * 1024 * 1024,
)
