@file:OptIn(ExperimentalReadiumApi::class)

package az.pekstudios.pekbooks.feature.reader

import az.pekstudios.pekbooks.core.model.BookFont
import az.pekstudios.pekbooks.core.model.PageColors
import az.pekstudios.pekbooks.core.model.PageMargins
import az.pekstudios.pekbooks.core.model.ReadingLook
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The colors of Readium come from Android. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PageLookTest {

    @Test
    fun `without a choice the colors follow the phone`() {
        assertThat(ReadingLook().toPreferences(isPhoneDark = false).theme).isEqualTo(Theme.LIGHT)
        assertThat(ReadingLook().toPreferences(isPhoneDark = true).theme).isEqualTo(Theme.DARK)
    }

    @Test
    fun `chosen colors stay, whatever the phone does`() {
        val look = ReadingLook(colors = PageColors.SEPIA)

        assertThat(look.toPreferences(isPhoneDark = true).theme).isEqualTo(Theme.SEPIA)
    }

    @Test
    fun `size, font and margins reach the pages`() {
        val look = ReadingLook(textSize = 150, font = BookFont.SERIF, margins = PageMargins.WIDE)
        val preferences = look.toPreferences(isPhoneDark = false)

        assertThat(preferences.fontSize).isEqualTo(1.5)
        assertThat(preferences.fontFamily).isEqualTo(FontFamily.SERIF)
        assertThat(preferences.pageMargins).isEqualTo(2.0)
    }

    @Test
    fun `the book's own font stays until another one is chosen`() {
        assertThat(ReadingLook().toPreferences(isPhoneDark = false).fontFamily).isNull()
    }
}
