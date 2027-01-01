package az.pekstudios.pekbooks.feature.reader

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator

/** The pages that are on the screen, so that other parts of the reader can turn them. */
@Stable
internal class BookPagesState(val placesBeforeLinks: PlacesBeforeLinks) {
    internal var navigator: EpubNavigatorFragment? by mutableStateOf(null)

    /** Opens a chapter. That is a new place to read, with no way back to a link. */
    fun open(link: Link) {
        placesBeforeLinks.forget()
        navigator?.go(link, animated = false)
    }

    fun open(place: Locator) {
        navigator?.go(place, animated = false)
    }
}
