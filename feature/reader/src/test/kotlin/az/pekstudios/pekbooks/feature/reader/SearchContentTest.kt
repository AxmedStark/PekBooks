package az.pekstudios.pekbooks.feature.reader

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import az.pekstudios.platform.ui.theme.PekTheme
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
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class SearchContentTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(SearchUiState())
    private val searches = mutableListOf<String>()
    private var opened: Locator? = null

    @Test
    fun `the button opens an empty search, ready to type`() {
        openSearch()

        compose.onNodeWithText("Search in this book").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("duck")
        compose.onNode(hasSetTextAction()).performImeAction()

        assertThat(searches).containsExactly("duck")
    }

    @Test
    fun `a found place opens, without the list and the bars`() {
        state = SearchUiState("duck", listOf(FIRST, SECOND))
        openSearch()
        compose.onNodeWithText("80 %").assertIsDisplayed()

        compose.onNodeWithText("The little duck flew.").performClick()

        assertThat(opened).isEqualTo(FIRST)
        compose.onNodeWithText("80 %").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
    }

    @Test
    fun `the last search is still there, and can be cleared`() {
        state = SearchUiState("duck", listOf(FIRST))
        openSearch()
        compose.onNodeWithText("duck").assertIsDisplayed()

        compose.onNodeWithContentDescription("Clear").performClick()

        assertThat(searches).containsExactly("")
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `it says when nothing was found, but not while it still searches`() {
        state = SearchUiState("cat", isSearching = true)
        openSearch()
        compose.onNodeWithText("Nothing found for “cat”").assertDoesNotExist()

        state = SearchUiState("cat")

        compose.onNodeWithText("Nothing found for “cat”").assertIsDisplayed()
    }

    @Test
    fun `it says when there are more places than it shows`() {
        state = SearchUiState("a", List(MAX_FOUND) { FIRST })
        openSearch()

        compose.onNodeWithText("Only the first 500 places", substring = true).assertIsDisplayed()
    }

    @Test
    fun `back closes only the search`() {
        openSearch()

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Search in this book").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        assertThat(compose.activity.isFinishing).isFalse()
    }

    @Test
    fun `a snippet is short and is cut between words`() {
        val snippet = FIRST.copy(
            text = Locator.Text(
                before = "word ".repeat(40) + "little\n  ",
                highlight = "duck",
                after = "s flew. " + "word ".repeat(40),
            ),
        ).toSnippet()

        assertThat(snippet.before).matches("…(word )+little ")
        assertThat(snippet.found).isEqualTo("duck")
        assertThat(snippet.after).matches("s flew\\.( word)+…")
        assertThat(snippet.before.length).isLessThan(50)
        assertThat(snippet.after.length).isLessThan(100)
    }

    private fun openSearch() {
        compose.setContent {
            PekTheme {
                ReaderContent(
                    uiState = ReaderUiState(PREVIEW_BOOK),
                    onBackClick = {},
                    onRetry = {},
                    onChapterClick = {},
                    onLookChange = {},
                    onPageShown = {},
                    search = BookSearch(state, { _, text -> searches += text }, { opened = it }),
                ) { _, onTap, _ ->
                    Text("page", modifier = Modifier.padding(top = 100.dp).clickable(onClick = onTap))
                }
            }
        }
        compose.onNodeWithText("page").performClick()
        compose.onNodeWithContentDescription("Search").performClick()
    }

    private companion object {
        val FIRST = Locator(
            checkNotNull(Url("c1.xhtml")),
            MediaType.XHTML,
            title = "The egg",
            locations = Locator.Locations(totalProgression = 0.12),
            text = Locator.Text(before = "The little ", highlight = "duck", after = " flew."),
        )
        val SECOND = FIRST.copy(
            title = "Home",
            locations = Locator.Locations(totalProgression = 0.8),
            text = Locator.Text(before = "A ", highlight = "duck", after = " came."),
        )
    }
}
