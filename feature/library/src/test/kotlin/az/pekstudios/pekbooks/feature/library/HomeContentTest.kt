package az.pekstudios.pekbooks.feature.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.FolderBook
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
class HomeContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()

    @Test
    fun `without books it explains itself and offers to open one`() {
        show(HomeUiState(books = emptyList()))

        compose.onNodeWithText("never uploads your books", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Open a book").performClick()
        compose.onNodeWithText("Choose a folder").performClick()
        compose.onNodeWithText("Find books").performClick()

        assertThat(events).containsExactly("choose a file", "choose a folder", "search").inOrder()
    }

    /** Otherwise the text for a new user would flash at every start. */
    @Test
    fun `it does not say that there are no books before it knows`() {
        show(HomeUiState())

        compose.onNodeWithText("Open a book").assertDoesNotExist()
    }

    @Test
    fun `it does not say that there are no books while it looks into the folder`() {
        show(HomeUiState(books = emptyList(), folder = FolderUiState(isLoading = true)))

        compose.onNodeWithText("Open a book").assertDoesNotExist()
    }

    /** A list with keys stays at the book that was first, and hides a new one above it. */
    @Test
    fun `a new book is on the screen at once`() {
        var books by mutableStateOf(MANY)
        compose.setContent { PekTheme { HomeContent(HomeUiState(books), HomeActions()) } }
        val top = compose.onNodeWithText("Book 1").getUnclippedBoundsInRoot().top

        books = listOf(DUCK) + MANY

        compose.onNodeWithText("Duck").assertTopPositionInRootIsEqualTo(top)
    }

    @Test
    fun `a new book does not move a list that the user has scrolled`() {
        var books by mutableStateOf(MANY)
        compose.setContent { PekTheme { HomeContent(HomeUiState(books), HomeActions()) } }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)

        books = listOf(DUCK) + MANY

        compose.onNodeWithText("Book 21").assertIsDisplayed()
        compose.onNodeWithText("Duck").assertDoesNotExist()
    }

    @Test
    fun `a book in the folder can be opened`() {
        show(HomeUiState(listOf(DUCK), FolderUiState(listOf(TOAD))))

        compose.onNodeWithText("Duck").assertIsDisplayed()
        compose.onNodeWithText("Toad").performClick()
        compose.onNodeWithContentDescription("Choose a folder").performClick()

        assertThat(events).containsExactly("open file toad", "choose a folder").inOrder()
    }

    @Test
    fun `a folder without new books says so`() {
        show(HomeUiState(books = emptyList(), folder = FolderUiState(books = emptyList())))

        compose.onNodeWithText("no new books", substring = true).assertIsDisplayed()
    }

    /** For example on a memory card that was taken out. */
    @Test
    fun `a folder that can't be read leaves the other books, and can be tried again or removed`() {
        show(HomeUiState(listOf(DUCK), FolderUiState(error = DataError.File.Unavailable)))

        compose.onNodeWithText("Duck").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithContentDescription("Remove the folder").performClick()
        compose.onNodeWithText("Your files stay", substring = true).assertIsDisplayed()
        assertThat(events).containsExactly("retry")
        compose.onNodeWithText("Remove").performClick()

        assertThat(events).containsExactly("retry", "remove the folder").inOrder()
    }

    @Test
    fun `a book shows its author and how far it is read, and can be opened`() {
        show(HomeUiState(listOf(DUCK, FROG)))

        compose.onNodeWithText("Ann", substring = true).assertIsDisplayed()
        compose.onNodeWithText("37 % read", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Frog").performClick()
        compose.onNodeWithContentDescription("Open a book").performClick()
        compose.onNodeWithContentDescription("Find books").performClick()

        assertThat(events).containsExactly("open frog", "choose a file", "search").inOrder()
    }

    /** The copy may be the only one that is left. */
    @Test
    fun `a book is removed only after a question`() {
        show(HomeUiState(listOf(DUCK, FROG)))

        compose.onNodeWithContentDescription("Remove Duck").performClick()
        compose.onNodeWithText("The original stays", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertThat(events).isEmpty()

        compose.onNodeWithContentDescription("Remove Duck").performClick()
        compose.onNodeWithText("Remove").performClick()

        assertThat(events).containsExactly("remove duck")
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    private fun show(uiState: HomeUiState) = compose.setContent {
        PekTheme {
            HomeContent(
                uiState = uiState,
                actions = HomeActions(
                    onSearchClick = { events += "search" },
                    onOpenClick = { events += "choose a file" },
                    onBookClick = { events += "open ${it.key}" },
                    onFileChosen = { events += "open file $it" },
                    onRemove = { events += "remove ${it.key}" },
                    folder = FolderActions(
                        onChooseClick = { events += "choose a folder" },
                        onRemove = { events += "remove the folder" },
                        onRetry = { events += "retry" },
                    ),
                ),
            )
        }
    }

    private companion object {
        val DUCK = Book(BookId("duck"), "Duck", "Ann", progress = 0.379)
        val FROG = Book(BookId("frog"), "Frog")
        val TOAD = FolderBook("toad", "Toad")
        val MANY = List(30) { Book(BookId("$it"), "Book ${it + 1}") }
    }
}
