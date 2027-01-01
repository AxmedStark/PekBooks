package az.pekstudios.pekbooks.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
internal class BookPagesState(
    val placesBeforeLinks: PlacesBeforeLinks,
    private val scope: CoroutineScope,
    found: MutableState<Locator?> = mutableStateOf(null),
) {
    internal var navigator: Navigator? by mutableStateOf(null)
    private var secondJump: Job? = null
    private var found by found

    /** The words that were searched for, to be marked on the page. Whoever reads on does not need the mark any more. */
    val marked: Locator? get() = found.takeUnless { placesBeforeLinks.isEmpty }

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

    /** Opens a place that the search found. Back goes to the text from before the search, also after many places. */
    fun openFound(place: Locator) {
        val placeBefore = if (marked == null) navigator?.currentLocator?.value else placesBeforeLinks.takeLast()
        placeBefore?.let(placesBeforeLinks::onLinkClick)
        open(place)
        found = place
        jumpAgain { it.go(place, animated = false) }
    }

    /** The search starts again, so Back does not go to the text from before it any more. */
    fun forgetFound() {
        placesBeforeLinks.forget()
        secondJump?.cancel()
        found = null
    }

    fun open(place: Locator) {
        found = null
        secondJump?.cancel()
        navigator?.go(place, animated = false)
    }

    private fun jump(link: Link) {
        found = null
        secondJump?.cancel()
        navigator?.go(link, animated = false)
        if (link.url().fragment != null) jumpAgain { it.go(link, animated = false) }
    }

    /**
     * Readium moves another page to its start before it looks for the place. A page that stood there
     * before does not notice the move, and stays at the start. Asking again brings it to the place.
     */
    private fun jumpAgain(jump: (Navigator) -> Unit) {
        secondJump = scope.launch {
            delay(SETTLE_TIME)
            navigator?.let(jump)
        }
    }
}

@Composable
internal fun rememberBookPagesState(): BookPagesState {
    val placesBeforeLinks = rememberSaveable(saver = PlacesBeforeLinks.Saver) { PlacesBeforeLinks() }
    // Turning the phone makes the screen again, and the words should still be marked then.
    val found = rememberSaveable { mutableStateOf<Locator?>(null) }
    val scope = rememberCoroutineScope()
    return remember { BookPagesState(placesBeforeLinks, scope, found) }
}
