package az.pekstudios.pekbooks

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.testing.epubWith
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** From the file of another app to the reader, with the real application. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenWithTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a book from another app opens in the reader and stays in the list`() {
        giveOutBook()

        launch(openWith(DUCK)).use { scenario ->
            lateinit var activity: MainActivity
            scenario.onActivity { activity = it }
            waitForReader(activity)
            compose.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }

            waitFor("My books")
            waitFor(TITLE)
        }
    }

    @Test
    fun `a file that can't be read says so, and leads back to the first screen`() {
        launch(openWith(GONE)).use {
            waitFor("Retry")
            compose.onNodeWithContentDescription("Back").performClick()

            waitFor(FIRST_SCREEN)
        }
    }

    @Test
    fun `a book can arrive while the app is open`() {
        giveOutBook()

        // An ActivityScenario would lose the activity, because it finds it by its first intent.
        Robolectric.buildActivity(MainActivity::class.java).use { activity ->
            activity.setup()
            waitFor(FIRST_SCREEN)

            activity.newIntent(openWith(DUCK))

            waitForReader(activity.get())
        }
    }

    /** Android creates the activity again, with the same intent. */
    @Test
    fun `turning the phone does not open the file again`() {
        launch(openWith(GONE)).use { scenario ->
            waitFor("Retry")
            compose.onNodeWithContentDescription("Back").performClick()
            waitFor(FIRST_SCREEN)

            scenario.recreate()

            waitFor(FIRST_SCREEN)
            compose.onNodeWithText("Retry").assertDoesNotExist()
        }
    }

    /** Android sends the old intent again, but the permission for the file has ended. */
    @Test
    fun `coming back from the recent apps starts with the first screen`() {
        launch(openWith(GONE).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)).use {
            waitFor(FIRST_SCREEN)
            compose.onNodeWithText("Retry").assertDoesNotExist()
        }
    }

    private fun launch(intent: Intent): ActivityScenario<MainActivity> =
        ActivityScenario.launch(intent.setClass(app, MainActivity::class.java))

    private fun openWith(address: String) =
        Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(address), "application/epub+zip")

    private fun waitFor(text: String) = compose.waitUntil(TIMEOUT_MS) {
        runCatching { compose.onNodeWithText(text).assertIsDisplayed() }.isSuccess
    }

    /** It starts without bars, so there is only the view with the pages of the book. */
    private fun waitForReader(activity: MainActivity) = compose.waitUntil(TIMEOUT_MS) {
        compose.waitForIdle()
        compose.runOnUiThread { activity.supportFragmentManager.fragments.isNotEmpty() }
    }

    private fun giveOutBook() =
        shadowOf(app.contentResolver).registerInputStream(Uri.parse(DUCK), epubWith(TITLE).inputStream())

    private companion object {
        const val DUCK = "content://files.example/Duck.epub"
        const val GONE = "content://files.example/gone"
        const val TITLE = "The Space Duck"
        const val FIRST_SCREEN = "Open a book"
        const val TIMEOUT_MS = 10_000L
    }
}
