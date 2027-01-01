package az.pekstudios.pekbooks.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import org.readium.r2.shared.publication.Locator

/** Enough for a long note. Arriving at the note counts too. */
private const val MAX_PAGES_AFTER_LINK = 5

/** The saved state of a screen has little room. */
private const val MAX_PLACES = 20

/**
 * Where the user was before they tapped a link inside the book, such as the number of a note.
 * Whoever reads on after a link has moved there, so its place is forgotten.
 */
@Stable
internal class PlacesBeforeLinks(places: List<Locator> = emptyList()) {
    private var places by mutableStateOf(places)
    private var pagesAfterLink = 0

    val isEmpty: Boolean get() = places.isEmpty()

    fun onLinkClick(place: Locator) {
        places = (places + place).takeLast(MAX_PLACES)
        pagesAfterLink = 0
    }

    fun onPlaceChange() {
        if (++pagesAfterLink > MAX_PAGES_AFTER_LINK) forget()
    }

    fun takeLast(): Locator? {
        val last = places.lastOrNull()
        places = places.dropLast(1)
        pagesAfterLink = 0
        return last
    }

    fun forget() {
        places = emptyList()
    }

    companion object {
        val Saver = listSaver(save = { it.places }, restore = ::PlacesBeforeLinks)
    }
}

/** The arrow in the title still leaves the book at once. */
@Composable
internal fun BackToText(places: PlacesBeforeLinks, onReturn: (Locator) -> Unit) {
    BackHandler(enabled = !places.isEmpty) { places.takeLast()?.let(onReturn) }
}
