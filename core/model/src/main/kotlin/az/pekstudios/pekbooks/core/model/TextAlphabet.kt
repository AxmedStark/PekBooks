package az.pekstudios.pekbooks.core.model

/** How the letters of a text file can be written. The file itself does not say it, so the guess of the app can be wrong. */
enum class TextAlphabet(val charset: String) {
    UNICODE("UTF-8"),
    CYRILLIC_WINDOWS("windows-1251"),
    CYRILLIC_KOI8("KOI8-R"),
    CYRILLIC_DOS("IBM866"),
    TURKISH("windows-1254"),
    CENTRAL_EUROPEAN("windows-1250"),
}
