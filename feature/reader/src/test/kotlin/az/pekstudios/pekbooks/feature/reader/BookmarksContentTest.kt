package az.pekstudios.pekbooks.feature.reader

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.model.Bookmark
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.LocalizedString
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class BookmarksContentTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var bookmarks by mutableStateOf(emptyList<Bookmark>())
    private var isPageMarked by mutableStateOf(false)
    private var opened: Locator? = null

    @Test
    fun `the button marks the page and shows that it is marked`() {
        showText()

        compose.onNodeWithContentDescription("Add a bookmark").performClick()

        compose.onNodeWithContentDescription("Remove the bookmark").performClick()
        compose.onNodeWithContentDescription("Add a bookmark").assertIsDisplayed()
    }

    @Test
    fun `a bookmark of the list opens, without the list and the bars`() {
        bookmarks = listOf(EGG, HOME)
        showText()

        compose.onNodeWithContentDescription("Contents").performClick()
        compose.onNodeWithText("Bookmarks").performClick()
        compose.onNodeWithText("80 %").assertIsDisplayed()
        compose.onNodeWithText("12 %").performClick()

        assertThat(opened).isEqualTo(PLACE)
        compose.onNodeWithText("80 %").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
    }

    @Test
    fun `a bookmark can be removed in the list`() {
        bookmarks = listOf(EGG, HOME)
        showText()
        compose.onNodeWithContentDescription("Contents").performClick()
        compose.onNodeWithText("Bookmarks").performClick()

        compose.onNodeWithContentDescription("Remove the bookmark at 12 %").performClick()

        assertThat(bookmarks).containsExactly(HOME)
        compose.onNodeWithText("80 %").assertIsDisplayed()
    }

    @Test
    fun `without bookmarks there is only the contents list`() {
        showText()

        compose.onNodeWithContentDescription("Contents").performClick()

        compose.onNodeWithText("The first flight").assertIsDisplayed()
        compose.onNodeWithText("Bookmarks").assertDoesNotExist()
    }

    @Test
    fun `a book without chapters has a list as soon as it has a bookmark`() {
        val book = Publication(Manifest(metadata = Metadata(localizedTitle = LocalizedString("The Space Duck"))))
        showText(BookFile.Text(book))
        compose.onNodeWithContentDescription("Bookmarks").assertDoesNotExist()

        bookmarks = listOf(EGG)
        compose.onNodeWithContentDescription("Bookmarks").performClick()
        compose.onNodeWithText("The egg").assertIsDisplayed()

        // The last one closes the list, and a new one does not open it again.
        compose.onNodeWithContentDescription("Remove the bookmark at 12 %").performClick()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        compose.runOnIdle { bookmarks = listOf(EGG) }
        compose.onNodeWithText("The egg").assertDoesNotExist()
    }

    @Test
    fun `back closes only the list of a PDF`() {
        bookmarks = listOf(pdfPage(7))
        showPdf()
        compose.onNodeWithContentDescription("Bookmarks").performClick()

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Page 8").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        assertThat(compose.activity.isFinishing).isFalse()
    }

    @Test
    fun `a page of a PDF is marked, and opens from the list`() {
        bookmarks = listOf(pdfPage(7))
        showPdf()
        compose.onNodeWithContentDescription("Add a bookmark").performClick()
        compose.onNodeWithContentDescription("Remove the bookmark").assertIsDisplayed()

        compose.onNodeWithContentDescription("Bookmarks").performClick()
        compose.onNodeWithText("Page 8").performClick()

        compose.onNodeWithContentDescription("Page 8").assertIsDisplayed()
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
    }

    private fun state() = PageBookmarks(
        all = bookmarks,
        isPageMarked = isPageMarked,
        onToggle = { isPageMarked = !isPageMarked },
        onRemove = { bookmarks -= it },
    )

    private fun showText(book: BookFile.Text = PREVIEW_BOOK) {
        compose.setContent {
            PekTheme {
                ReaderContent(
                    uiState = ReaderUiState(
                        book,
                        place = PLACE.copy(locations = Locator.Locations(totalProgression = 0.5)),
                    ),
                    onBackClick = {},
                    onRetry = {},
                    onChapterClick = {},
                    onLookChange = {},
                    onPageShown = {},
                    bookmarks = state(),
                    onBookmarkClick = { opened = it },
                ) { _, onTap, _ ->
                    Text("page", modifier = Modifier.padding(top = 100.dp).clickable(onClick = onTap))
                }
            }
        }
        compose.onNodeWithText("page").performClick()
    }

    private fun showPdf() {
        compose.setContent {
            PekTheme {
                Box {
                    OpenPdf("The Space Duck", pageCount = 10, startPage = 0, ::draw, {}, {}, state())
                }
            }
        }
        compose.onRoot().performTouchInput {
            down(center)
            up()
        }
        // It could still become a double tap.
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Suppress("UNUSED_PARAMETER")
    private suspend fun draw(index: Int, width: Int): PekResult<Bitmap> =
        PekResult.Success(Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888))

    private companion object {
        val PLACE = Locator(
            checkNotNull(Url("c1.xhtml")),
            MediaType.XHTML,
            title = "The egg",
            locations = Locator.Locations(progression = 0.5, totalProgression = 0.12),
        )
        val EGG = Bookmark(PLACE.toJSON().toString(), title = "The egg", progress = 0.12)
        val HOME = Bookmark(PLACE.copy(title = "Home").toJSON().toString(), title = "Home", progress = 0.8)

        fun pdfPage(page: Int) = Bookmark("$page", title = null, progress = 0.8)
    }
}
