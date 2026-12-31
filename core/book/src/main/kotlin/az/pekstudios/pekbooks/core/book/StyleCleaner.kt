package az.pekstudios.pekbooks.core.book

/** CSS of a book, from a file, a `<style>` or a `style="…"`. Nothing in it loads from outside. */
internal fun cleanStyle(css: String): String = css
    .replace(CSS_ESCAPE) { escape ->
        val plain = escape.sign()
        if (plain != null && (plain.isLetterOrDigit() || plain in "@(:/-")) plain.toString() else escape.value
    }
    .replace(CSS_IMPORT, "")
    .replace(CSS_OUTSIDE, "none")
    .replace(CSS_ADDRESS) { it.groupValues[1] + safeAddress(it.groupValues[2].withoutEscapes()) }
    // So that no style can end its own element.
    .replace("</", "<\\/")

/**
 * Browsers accept signs in an address that the Java class `URI` does not. Readium uses that class
 * for every file a page asks for, and the app would crash with a picture named "map [2].png".
 */
internal fun safeAddress(address: String): String = if (DATA_ADDRESS.matchesAt(address, 0)) {
    address
} else {
    address.replace(UNSAFE_SIGN) { "%%%02X".format(it.value.single().code) }
}

private fun String.withoutEscapes(): String = replace(CSS_ESCAPE) { escape ->
    escape.sign()?.toString()?.takeIf { UNSAFE_SIGN.matches(it) } ?: escape.value
}

/** The sign behind an escape such as `\5b` or `\[`, if it is a plain one. */
private fun MatchResult.sign(): Char? {
    val (code, sign) = destructured
    return if (code.isEmpty()) sign.single() else code.toInt(radix = 16).takeIf { it < 0x80 }?.toChar()
}

private val CSS_ESCAPE = Regex("""\\(?:([0-9a-fA-F]{1,6})\s?|([^\n]))""")
private val CSS_IMPORT = Regex("""@import[^;]*(;|$)""", RegexOption.IGNORE_CASE)
private val CSS_OUTSIDE = Regex(
    """url\(\s*['"]?\s*(?:(?!data:(?:image|font|application)/)[a-z][a-z0-9+.-]*:|//|\\)[^)]*\)?""",
    RegexOption.IGNORE_CASE,
)
private val CSS_ADDRESS = Regex("""(url\(\s*)("[^"]*"|'[^']*'|[^)"']*)""", RegexOption.IGNORE_CASE)
private val DATA_ADDRESS = Regex("""\s*['"]?\s*data:""", RegexOption.IGNORE_CASE)
private val UNSAFE_SIGN = Regex("""[\[\]{}|^`]|%(?![0-9a-fA-F]{2})""")
