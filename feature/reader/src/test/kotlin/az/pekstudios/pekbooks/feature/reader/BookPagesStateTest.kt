package az.pekstudios.pekbooks.feature.reader

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.navigator.Navigator
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookPagesStateTest {

    private val navigator = FakeNavigator()
    private val places = PlacesBeforeLinks()

    /** Readium may stop at the start of a page that it has shown before. */
    @Test
    fun `a place inside a page is asked for again when the page has settled`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.open(NOTE)
        runCurrent()
        assertThat(navigator.opened).containsExactly(NOTE)

        advanceUntilIdle()
        assertThat(navigator.opened).containsExactly(NOTE, NOTE)
    }

    @Test
    fun `a whole page is asked for once`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.open(CHAPTER)
        advanceUntilIdle()

        assertThat(navigator.opened).containsExactly(CHAPTER)
    }

    @Test
    fun `whoever goes back at once is not sent to the note again`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.follow(NOTE)
        pages.open(checkNotNull(places.takeLast()))
        advanceUntilIdle()

        assertThat(navigator.opened).containsExactly(NOTE, TEXT).inOrder()
    }

    @Test
    fun `a link can be undone, a chapter from the contents can't`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.follow(NOTE)
        assertThat(places.isEmpty).isFalse()

        pages.open(CHAPTER)
        assertThat(places.isEmpty).isTrue()
    }

    @Test
    fun `back from a bookmark does not go to an old link`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }
        pages.follow(NOTE)

        pages.openBookmark(TEXT)
        advanceUntilIdle()

        assertThat(places.isEmpty).isTrue()
        assertThat(navigator.opened).containsExactly(NOTE, TEXT).inOrder()
    }

    private class FakeNavigator : Navigator {
        val opened = mutableListOf<Any>()

        override val currentLocator = MutableStateFlow(TEXT)

        override fun go(locator: Locator, animated: Boolean): Boolean = opened.add(locator)

        override fun go(link: Link, animated: Boolean): Boolean = opened.add(link)
    }

    private companion object {
        val CHAPTER = Link(checkNotNull(Url("2.xhtml")))
        val NOTE = Link(checkNotNull(Url("2.xhtml#n18")))
        val TEXT = Locator(checkNotNull(Url("1.xhtml")), MediaType.XHTML)
    }
}
