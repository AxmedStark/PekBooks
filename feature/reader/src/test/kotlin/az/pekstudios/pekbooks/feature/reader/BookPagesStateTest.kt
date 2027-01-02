package az.pekstudios.pekbooks.feature.reader

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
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

    @get:Rule
    val compose = createComposeRule()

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

    @Test
    fun `a found place is marked, and can be undone like a link`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.openFound(FOUND)
        assertThat(navigator.opened).containsExactly(FOUND)
        assertThat(pages.marked).isEqualTo(FOUND)

        pages.open(checkNotNull(places.takeLast()))
        assertThat(navigator.opened).containsExactly(FOUND, TEXT).inOrder()
        assertThat(pages.marked).isNull()
    }

    /** From another chapter Readium may stop at the page that was open there before. */
    @Test
    fun `a found place is asked for again when the page has settled`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.openFound(FOUND)
        advanceUntilIdle()

        assertThat(navigator.opened).containsExactly(FOUND, FOUND)
    }

    /** Whoever looks at ten places does not want to go back through all of them. */
    @Test
    fun `back from the second found place goes to the text, not to the first one`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }

        pages.openFound(FOUND)
        navigator.currentLocator.value = FOUND
        pages.openFound(FOUND.copy(title = "another"))

        assertThat(pages.marked?.title).isEqualTo("another")
        assertThat(places.takeLast()).isEqualTo(TEXT)
        assertThat(places.isEmpty).isTrue()
    }

    @Test
    fun `the mark goes away when the user reads on or opens something else`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }
        pages.openFound(FOUND)
        assertThat(pages.marked).isEqualTo(FOUND)
        repeat(20) { places.onPlaceChange() }
        assertThat(pages.marked).isNull()

        pages.openFound(FOUND)
        pages.follow(NOTE)
        assertThat(pages.marked).isNull()

        pages.openFound(FOUND)
        pages.openBookmark(TEXT)
        assertThat(pages.marked).isNull()
    }

    /** With another alphabet the place can be gone. */
    @Test
    fun `a forgotten search leaves no mark, no way back and no jump`() = runTest {
        val pages = BookPagesState(places, scope = this).also { it.navigator = navigator }
        pages.openFound(FOUND)

        pages.forgetFound()
        advanceUntilIdle()

        assertThat(pages.marked).isNull()
        assertThat(places.isEmpty).isTrue()
        assertThat(navigator.opened).containsExactly(FOUND)
    }

    /** For example when the user turns the phone. */
    @Test
    fun `the mark is still there when Android makes the screen again`() {
        lateinit var pages: BookPagesState
        val restoration = StateRestorationTester(compose)
        restoration.setContent { pages = rememberBookPagesState() }
        compose.runOnIdle {
            pages.navigator = navigator
            pages.openFound(FOUND)
        }
        val before = pages

        restoration.emulateSavedInstanceStateRestore()

        compose.runOnIdle {
            assertThat(pages).isNotSameInstanceAs(before)
            assertThat(pages.marked).isEqualTo(FOUND)
        }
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
        val FOUND = Locator(
            checkNotNull(Url("3.xhtml")),
            MediaType.XHTML,
            text = Locator.Text(highlight = "duck"),
        )
        val TEXT = Locator(checkNotNull(Url("1.xhtml")), MediaType.XHTML)
    }
}
