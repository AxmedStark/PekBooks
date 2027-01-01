package az.pekstudios.pekbooks.feature.reader

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.readium.r2.navigator.Navigator
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import kotlin.time.Duration.Companion.milliseconds

/** Some frames, so that the page knows where it really is. */
private val SETTLE_TIME = 150.milliseconds

/** The pages that are on the screen, so that other parts of the reader can turn them. */
@Stable
internal class BookPagesState(val placesBeforeLinks: PlacesBeforeLinks, private val scope: CoroutineScope) {
    internal var navigator: Navigator? by mutableStateOf(null)
    private var secondJump: Job? = null

    /** Opens a chapter. That is a new place to read, with no way back to a link. */
    fun open(link: Link) {
        placesBeforeLinks.forget()
        jump(link)
    }

    /** Opens a link of the text. */
    fun follow(link: Link) {
        navigator?.let { placesBeforeLinks.onLinkClick(it.currentLocator.value) }
        jump(link)
    }

    /** A new place to read too. */
    fun openBookmark(place: Locator) {
        placesBeforeLinks.forget()
        open(place)
    }

    fun open(place: Locator) {
        secondJump?.cancel()
        navigator?.go(place, animated = false)
    }

    /**
     * Readium moves another page to its start before it looks for the place. A page that stood there
     * before does not notice the move, and stays at the start. Asking again brings it to the place.
     */
    private fun jump(link: Link) {
        secondJump?.cancel()
        navigator?.go(link, animated = false)
        if (link.url().fragment == null) return
        secondJump = scope.launch {
            delay(SETTLE_TIME)
            navigator?.go(link, animated = false)
        }
    }
}
