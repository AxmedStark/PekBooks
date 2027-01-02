package az.pekstudios.pekbooks.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import az.pekstudios.pekbooks.core.model.CatalogBook
import az.pekstudios.pekbooks.core.model.CatalogBookId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchContentTest {

    @get:Rule
    val compose = createComposeRule()

    private var text by mutableStateOf("")
    private var uiState by mutableStateOf<SearchUiState>(SearchUiState.Idle)
    private val events = mutableListOf<String>()

    /** What is typed leaves the phone, so the user learns first where it goes. */
    @Test
    fun `it says who gets the text, and is ready for typing`() {
        show(SearchUiState.Idle)

        compose.onNodeWithText("Open Library", substring = true).assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNode(hasSetTextAction()).performTextInput("duck")

        assertThat(text).isEqualTo("duck")
    }

    @Test
    fun `the clear button empties the field and keeps it ready for typing`() {
        text = "duck"
        show(SearchUiState.Idle)

        compose.onNodeWithContentDescription("Clear the search").performClick()

        assertThat(text).isEmpty()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithContentDescription("Clear the search").assertDoesNotExist()
    }

    @Test
    fun `a book shows its authors and its year`() {
        show(SearchUiState.Found(listOf(DUCK)))

        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        compose.onNodeWithText("Ann Frog, Ben Toad").assertIsDisplayed()
        compose.onNodeWithText("2019").assertIsDisplayed()
    }

    @Test
    fun `says that nothing was found`() {
        show(SearchUiState.Nothing("zzz"))

        compose.onNodeWithText("No books match “zzz”.").assertIsDisplayed()
    }

    @Test
    fun `an error can be tried again, and the arrow leads back`() {
        show(SearchUiState.Failed(DataError.Server))

        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(events).containsExactly("retry", "back").inOrder()
    }

    @Test
    fun `more books are loaded only at the end of the list`() {
        show(SearchUiState.Found(MANY, hasMore = true))
        assertThat(events).isEmpty()

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(MANY.size)
        compose.waitForIdle()

        assertThat(events).containsExactly("more")
    }

    /** All books of a page can be known already, then the end of the list stays on the screen. */
    @Test
    fun `a page without new books is not the end`() {
        show(SearchUiState.Found(listOf(DUCK), hasMore = true, page = 1))
        compose.waitForIdle()

        uiState = SearchUiState.Found(listOf(DUCK), hasMore = true, page = 2)
        compose.waitForIdle()

        assertThat(events).containsExactly("more", "more")
    }

    @Test
    fun `a next page that fails is tried again only by a tap`() {
        show(SearchUiState.Found(listOf(DUCK), hasMore = true, moreError = DataError.Network))
        compose.waitForIdle()
        assertThat(events).isEmpty()

        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()

        assertThat(events).containsExactly("more")
    }

    @Test
    fun `another search starts at its first book`() {
        show(SearchUiState.Found(MANY))
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(MANY.lastIndex)

        uiState = SearchUiState.Loading
        compose.waitForIdle()
        uiState = SearchUiState.Found(listOf(DUCK) + MANY)

        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
    }

    private fun show(state: SearchUiState) {
        uiState = state
        compose.setContent {
            PekTheme {
                SearchContent(
                    text = text,
                    uiState = uiState,
                    actions = SearchActions(
                        onTextChange = { text = it },
                        onRetry = { events += "retry" },
                        onLoadMore = { events += "more" },
                        onBackClick = { events += "back" },
                    ),
                )
            }
        }
    }

    private companion object {
        val DUCK = CatalogBook(CatalogBookId("OL1W"), "The Space Duck", listOf("Ann Frog", "Ben Toad"), year = 2019)
        val MANY = List(40) { CatalogBook(CatalogBookId("OL${it + 10}W"), "Book ${it + 1}") }
    }
}
