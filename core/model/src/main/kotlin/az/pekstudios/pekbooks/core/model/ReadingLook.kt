package az.pekstudios.pekbooks.core.model

/** How the text of every book looks. */
data class ReadingLook(
    /** In percent of the normal size. */
    val textSize: Int = NORMAL_TEXT_SIZE,
    val font: BookFont = BookFont.OF_THE_BOOK,
    /** Null follows the phone: light by day, dark in its dark theme. */
    val colors: PageColors? = null,
    val margins: PageMargins = PageMargins.NORMAL,
) {
    val canBeSmaller: Boolean get() = textSize > SMALLEST_TEXT
    val canBeLarger: Boolean get() = textSize < LARGEST_TEXT

    fun smaller(): ReadingLook = copy(textSize = (textSize - TEXT_STEP).coerceAtLeast(SMALLEST_TEXT))

    fun larger(): ReadingLook = copy(textSize = (textSize + TEXT_STEP).coerceAtMost(LARGEST_TEXT))

    companion object {
        const val SMALLEST_TEXT = 60
        const val NORMAL_TEXT_SIZE = 100
        const val LARGEST_TEXT = 250
        private const val TEXT_STEP = 10
    }
}

enum class BookFont { OF_THE_BOOK, SERIF, SANS_SERIF }

enum class PageColors { LIGHT, SEPIA, DARK }

enum class PageMargins { NARROW, NORMAL, WIDE }
