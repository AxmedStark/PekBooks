package az.pekstudios.pekbooks.feature.reader

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.model.PageColors
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.LocalizedString
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderContentTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var openedChapter: Link? = null
    private var newLook: ReadingLook? = null
    private val alphabets = mutableListOf<TextAlphabet?>()
    private var isLeft = false
    private var retries = 0

    @Test
    fun `an open book shows its title and how far it is read`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))

        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        compose.onNodeWithText("37 %").assertIsDisplayed()
    }

    /** They would cover the first lines. */
    @Test
    fun `a book opens without bars, a tap shows them and the next one hides them`() {
        show(ReaderUiState(PREVIEW_BOOK, place = PLACE))
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
        compose.onNodeWithText("37 %").assertDoesNotExist()

        compose.onNodeWithText("page").performClick()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()

        compose.onNodeWithText("page").performClick()
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
    }

    @Test
    fun `a book that has no title inside shows the one of the list`() {
        val book = BookFile.Text(Publication(Manifest(metadata = Metadata(localizedTitle = null))))
        showWithBars(ReaderUiState(book, title = "notes"))

        compose.onNodeWithText("notes").assertIsDisplayed()
    }

    @Test
    fun `a chapter of the contents list opens, without the list and the bars`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))

        compose.onNodeWithContentDescription("Contents").performClick()
        compose.onNodeWithText("The first flight").performClick()

        assertThat(openedChapter?.title).isEqualTo("The first flight")
        compose.onNodeWithText("The first flight").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
    }

    @Test
    fun `back closes only the contents list`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))
        compose.onNodeWithContentDescription("Contents").performClick()

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("The first flight").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        assertThat(compose.activity.isFinishing).isFalse()
    }

    @Test
    fun `the look of the text can be changed`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))
        compose.onNodeWithContentDescription("How the text looks").performClick()

        compose.onNodeWithContentDescription("Larger text").performClick()
        assertThat(newLook).isEqualTo(ReadingLook(textSize = 110))

        compose.onNodeWithText("Sepia").performClick()
        assertThat(newLook).isEqualTo(ReadingLook(colors = PageColors.SEPIA))
    }

    @Test
    fun `a text file can be shown in another alphabet`() {
        val book = BookFile.Text(PREVIEW_BOOK.publication, isPlainText = true)
        showWithBars(ReaderUiState(book, place = PLACE, alphabet = TextAlphabet.TURKISH))
        compose.onNodeWithContentDescription("How the text looks").performClick()
        compose.onNodeWithText("Turkish, Western").performScrollTo().assertIsSelected()

        compose.onNodeWithText("Cyrillic (Windows)").performScrollTo().performClick()
        compose.onNodeWithText("Automatic").performScrollTo().performClick()

        assertThat(alphabets).containsExactly(TextAlphabet.CYRILLIC_WINDOWS, null).inOrder()
    }

    @Test
    fun `other books have no choice of alphabet`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))
        compose.onNodeWithContentDescription("How the text looks").performClick()

        compose.onNodeWithText("Wide").assertExists()
        compose.onNodeWithText("Automatic").assertDoesNotExist()
    }

    @Test
    fun `text at its limit cannot grow`() {
        showWithBars(
            ReaderUiState(PREVIEW_BOOK, place = PLACE, look = ReadingLook(textSize = ReadingLook.LARGEST_TEXT)),
        )
        compose.onNodeWithContentDescription("How the text looks").performClick()

        compose.onNodeWithContentDescription("Larger text").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Smaller text").assertIsEnabled()
    }

    @Test
    fun `a tap on the page closes only the panel`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))
        compose.onNodeWithContentDescription("How the text looks").performClick()

        compose.onNodeWithText("page").performClick()

        compose.onNodeWithText("Sepia").assertDoesNotExist()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
    }

    @Test
    fun `a book without chapters has no contents button`() {
        val book = Publication(Manifest(metadata = Metadata(localizedTitle = LocalizedString("Short"))))
        showWithBars(ReaderUiState(BookFile.Text(book)))

        compose.onNodeWithText("Short").assertIsDisplayed()
        compose.onNodeWithContentDescription("Contents").assertDoesNotExist()
    }

    /** A book must not reach the internet without the user knowing. */
    @Test
    fun `a link shows its address and opens the browser only after a yes`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))

        compose.onNodeWithText("link").performClick()
        compose.onNodeWithText("https://duck.example/a").assertIsDisplayed()
        assertThat(nextIntent()).isNull()

        compose.onNodeWithText("Open").performClick()

        val intent = checkNotNull(nextIntent())
        assertThat(intent.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.dataString).isEqualTo("https://duck.example/a")
        compose.onNodeWithText("https://duck.example/a").assertDoesNotExist()
    }

    @Test
    fun `no to a link opens nothing`() {
        showWithBars(ReaderUiState(PREVIEW_BOOK, place = PLACE))

        compose.onNodeWithText("link").performClick()
        compose.onNodeWithText("Cancel").performClick()

        assertThat(nextIntent()).isNull()
        compose.onNodeWithText("https://duck.example/a").assertDoesNotExist()
    }

    /** It could start any app on the phone. */
    @Test
    fun `a link that is no web page opens nothing`() {
        show(ReaderUiState(PREVIEW_BOOK, place = PLACE), link = "intent://scan/#Intent;scheme=zxing;end")

        compose.onNodeWithText("link").performClick()
        compose.onNodeWithText("Open").performClick()

        assertThat(nextIntent()).isNull()
    }

    @Test
    fun `an error can be tried again or left`() {
        show(ReaderUiState(error = DataError.File.Damaged))

        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(retries).isEqualTo(1)
        assertThat(isLeft).isTrue()
    }

    private fun showWithBars(uiState: ReaderUiState) {
        show(uiState)
        compose.onNodeWithText("page").performClick()
    }

    private fun show(uiState: ReaderUiState, link: String = "https://duck.example/a") = compose.setContent {
        PekTheme {
            ReaderContent(
                uiState = uiState,
                onBackClick = { isLeft = true },
                onRetry = { retries++ },
                onChapterClick = { openedChapter = it },
                onLookChange = { newLook = it },
                onPageShown = {},
                onAlphabetChange = { alphabets += it },
            ) { _, onTap, onLinkClick ->
                Column(modifier = Modifier.padding(top = 100.dp)) {
                    Text("page", modifier = Modifier.clickable(onClick = onTap))
                    Text("link", modifier = Modifier.clickable { onLinkClick(checkNotNull(AbsoluteUrl(link))) })
                }
            }
        }
    }

    private fun nextIntent(): Intent? = shadowOf(compose.activity).nextStartedActivity

    private companion object {
        val PLACE = Locator(
            checkNotNull(Url("c1.xhtml")),
            MediaType.XHTML,
            locations = Locator.Locations(totalProgression = 0.374),
        )
    }
}
