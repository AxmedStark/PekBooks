package az.pekstudios.pekbooks.core.book

import java.nio.charset.Charset

/** A text file doesn't say how its letters are written, so this looks at them. */
internal fun alphabetOf(bytes: ByteArray): Charset =
    STARTS.firstOrNull { (start, _) -> bytes.startsWith(start) }?.second
        ?: wideAlphabetOf(bytes)
        ?: if (bytes.isUtf8()) Charsets.UTF_8 else oldAlphabetOf(bytes)

/** Two bytes for each letter. In all languages of the users one of the two is nearly always the same few numbers. */
private fun wideAlphabetOf(bytes: ByteArray): Charset? {
    val pairs = bytes.size / 2
    if (pairs == 0 || bytes.size % 2 != 0) return null
    fun isWide(first: Int) = (first until bytes.size step 2).count { bytes[it] in WIDE } >= pairs * MOST
    return when {
        isWide(first = 1) -> Charsets.UTF_16LE
        isWide(first = 0) -> Charsets.UTF_16BE
        else -> null
    }
}

/** A few broken letters are fine, because in another alphabet nearly all of them would be broken. */
private fun ByteArray.isUtf8(): Boolean {
    val letters = String(this, Charsets.UTF_8).filter { it.code >= FIRST_FOREIGN }
    val broken = letters.count { it == '\uFFFD' }
    return broken * BROKEN_OF <= letters.length - broken
}

/** One byte for each letter: one of the three Russian alphabets, or the Turkish one, which has all of Western Europe. */
private fun oldAlphabetOf(bytes: ByteArray): Charset {
    val counts = IntArray(BYTES)
    bytes.forEach { counts[it.toInt() and 0xFF]++ }
    val latin = (('a'..'z') + ('A'..'Z')).sumOf { counts[it.code] }
    val foreign = (FIRST_FOREIGN until BYTES).sumOf { counts[it] }
    if (foreign <= latin) return charset("windows-1254")
    return RUSSIAN.filter { Charset.isSupported(it) }.map { charset(it) }.maxBy { alphabet ->
        COMMON_RUSSIAN.toByteArray(alphabet).sumOf { counts[it.toInt() and 0xFF] }
    }
}

private fun ByteArray.startsWith(start: ByteArray) = size >= start.size && start.indices.all { this[it] == start[it] }

private const val BYTES = 256
private const val FIRST_FOREIGN = 0x80
private const val BROKEN_OF = 10
private const val MOST = 0.9

private val STARTS = listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE).map { "\uFEFF".toByteArray(it) to it }

/** Latin, Turkish, Azerbaijani, Russian, and the signs like a long dash. */
private val WIDE = setOf<Byte>(0, 1, 2, 4, 0x20)
private val RUSSIAN = listOf("windows-1251", "KOI8-R", "IBM866")
private const val COMMON_RUSSIAN = "оеаинтсрвл"
