package az.pekstudios.pekbooks.feature.reader

import androidx.activity.ComponentActivity
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlacesBeforeLinksTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val places = PlacesBeforeLinks()

    @Test
    fun `back returns to the place before each link, the last one first`() {
        places.onLinkClick(TEXT)
        places.onLinkClick(NOTE)

        assertThat(places.takeLast()).isEqualTo(NOTE)
        assertThat(places.takeLast()).isEqualTo(TEXT)
        assertThat(places.takeLast()).isNull()
    }

    @Test
    fun `a long note can be read to its end`() {
        places.onLinkClick(TEXT)

        repeat(5) { places.onPlaceChange() }

        assertThat(places.takeLast()).isEqualTo(TEXT)
    }

    /** They stayed there to read, and Back would throw them out of their new place. */
    @Test
    fun `who reads on after a link does not return`() {
        places.onLinkClick(TEXT)

        repeat(6) { places.onPlaceChange() }

        assertThat(places.takeLast()).isNull()
    }

    @Test
    fun `pages turned before a link do not count`() {
        repeat(6) { places.onPlaceChange() }

        places.onLinkClick(TEXT)
        places.onPlaceChange()

        assertThat(places.takeLast()).isEqualTo(TEXT)
    }

    @Test
    fun `a turned phone keeps them`() {
        var shown = places
        val restoration = StateRestorationTester(compose)
        restoration.setContent { shown = rememberSaveable(saver = PlacesBeforeLinks.Saver) { places } }
        compose.runOnIdle { shown.onLinkClick(TEXT) }

        restoration.emulateSavedInstanceStateRestore()

        compose.runOnIdle {
            assertThat(shown).isNotSameInstanceAs(places)
            assertThat(shown.takeLast()).isEqualTo(TEXT)
        }
    }

    @Test
    fun `back returns to the text first and only then leaves the book`() {
        val returnedTo = mutableListOf<Locator>()
        compose.setContent { BackToText(places, onReturn = { returnedTo += it }) }
        compose.runOnIdle { places.onLinkClick(TEXT) }

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.runOnIdle {
            assertThat(returnedTo).containsExactly(TEXT)
            assertThat(compose.activity.isFinishing).isFalse()
        }

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.runOnIdle { assertThat(compose.activity.isFinishing).isTrue() }
    }

    private companion object {
        val TEXT = place("c1.xhtml")
        val NOTE = place("notes.xhtml")

        fun place(file: String) = Locator(
            checkNotNull(Url(file)),
            MediaType.XHTML,
            locations = Locator.Locations(progression = 0.5),
        )
    }
}
