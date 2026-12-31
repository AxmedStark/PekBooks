@file:OptIn(ExperimentalReadiumApi::class)

package az.pekstudios.pekbooks.feature.reader

import androidx.compose.ui.graphics.Color
import az.pekstudios.pekbooks.core.model.BookFont
import az.pekstudios.pekbooks.core.model.PageColors
import az.pekstudios.pekbooks.core.model.PageMargins
import az.pekstudios.pekbooks.core.model.ReadingLook
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi

private const val PERCENT = 100.0

/** Readium's name for the look. */
internal fun ReadingLook.toPreferences(isPhoneDark: Boolean) = EpubPreferences(
    fontSize = textSize / PERCENT,
    fontFamily = when (font) {
        BookFont.OF_THE_BOOK -> null
        BookFont.SERIF -> FontFamily.SERIF
        BookFont.SANS_SERIF -> FontFamily.SANS_SERIF
    },
    pageMargins = when (margins) {
        PageMargins.NARROW -> 0.5
        PageMargins.NORMAL -> 1.0
        PageMargins.WIDE -> 2.0
    },
    theme = colorsOn(isPhoneDark).toTheme(),
)

internal fun ReadingLook.colorsOn(isPhoneDark: Boolean): PageColors =
    colors ?: if (isPhoneDark) PageColors.DARK else PageColors.LIGHT

/** For the space around the pages, which must not stand out. */
internal val PageColors.background: Color get() = Color(toTheme().backgroundColor)

internal val PageColors.text: Color get() = Color(toTheme().contentColor)

private fun PageColors.toTheme(): Theme = when (this) {
    PageColors.LIGHT -> Theme.LIGHT
    PageColors.SEPIA -> Theme.SEPIA
    PageColors.DARK -> Theme.DARK
}
