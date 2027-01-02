package az.pekstudios.pekbooks

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** With the real application and manifest, so it also covers Hilt and the theme. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private lateinit var navController: NavHostController

    @Test
    fun `the app starts and offers to open a book`() {
        assertFirstScreen()
        compose.onNodeWithText("PekBooks").assertIsDisplayed()
    }

    @Test
    fun `the arrow of the reader leads back to the first screen`() {
        openReader()

        compose.onNodeWithContentDescription("Back").performClick()

        assertFirstScreen()
    }

    @Test
    fun `leaving the reader twice does not leave an empty screen`() {
        openReader()

        compose.runOnUiThread { repeat(2) { navController.leaveReader() } }

        assertFirstScreen()
    }

    @Test
    fun `books can be searched, and the arrow leads back`() {
        assertFirstScreen()

        compose.onNodeWithText("Find books").performClick()
        compose.onNodeWithText("Open Library", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()

        assertFirstScreen()
    }

    /** Samsung phones can stop drawing for good when an app is opened about four seconds after it was left. */
    @Test
    fun `a window that gets the focus asks for a new frame`() {
        compose.runOnUiThread {
            val window = shadowOf(compose.activity.window.decorView)
            window.clearWasInvalidated()

            compose.activity.onWindowFocusChanged(true)

            assertThat(window.wasInvalidated()).isTrue()
        }
    }

    /** The list of books is read in the background first. */
    private fun assertFirstScreen() {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithText("Open a book").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Open a book").assertIsDisplayed()
    }

    private fun openReader() {
        compose.runOnUiThread {
            compose.activity.setContent {
                navController = rememberNavController()
                PekTheme { PekBooksApp(MutableStateFlow(null), onFileHandled = {}, navController) }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread { navController.openReader(BOOK) }
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    private companion object {
        val BOOK = BookId("copy:1")
        const val TIMEOUT_MS = 10_000L
    }
}
