package az.pekstudios.pekbooks.feature.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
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
        show(emptyList())

        compose.onNodeWithText("never uploads", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Open a book").performClick()

        assertThat(events).containsExactly("choose a file")
    }

    /** Otherwise the text for a new user would flash at every start. */
    @Test
    fun `it does not say that there are no books before it knows`() {
        show(null)

        compose.onNodeWithText("Open a book").assertDoesNotExist()
    }

    @Test
    fun `a book shows its author and how far it is read, and can be opened`() {
        show(listOf(DUCK, FROG))

        compose.onNodeWithText("Ann", substring = true).assertIsDisplayed()
        compose.onNodeWithText("37 % read", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Frog").performClick()
        compose.onNodeWithContentDescription("Open a book").performClick()

        assertThat(events).containsExactly("open frog", "choose a file").inOrder()
    }

    /** The copy may be the only one that is left. */
    @Test
    fun `a book is removed only after a question`() {
        show(listOf(DUCK, FROG))

        compose.onNodeWithContentDescription("Remove Duck").performClick()
        compose.onNodeWithText("The original stays", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertThat(events).isEmpty()

        compose.onNodeWithContentDescription("Remove Duck").performClick()
        compose.onNodeWithText("Remove").performClick()

        assertThat(events).containsExactly("remove duck")
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    private fun show(books: List<Book>?) = compose.setContent {
        PekTheme {
            HomeContent(
                books = books,
                onOpenClick = { events += "choose a file" },
                onBookClick = { events += "open ${it.key}" },
                onRemove = { events += "remove ${it.key}" },
            )
        }
    }

    private companion object {
        val DUCK = Book(BookId("duck"), "Duck", "Ann", progress = 0.379)
        val FROG = Book(BookId("frog"), "Frog")
    }
}
