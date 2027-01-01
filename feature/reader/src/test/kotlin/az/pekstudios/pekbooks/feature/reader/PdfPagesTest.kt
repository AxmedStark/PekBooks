package az.pekstudios.pekbooks.feature.reader

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class PdfPagesTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shownPages = mutableListOf<Int>()
    private val widths = mutableSetOf<Int>()
    private var problem: DataError? = null
    private var isLeft = false

    @Test
    fun `it opens where the user stopped, sharp enough to zoom`() {
        show(startPage = 4)

        compose.onNodeWithContentDescription("Page 5").assertIsDisplayed()
        assertThat(shownPages).containsExactly(4)
        assertThat(widths).containsExactly(2 * 720)
    }

    @Test
    fun `a swipe turns the page`() {
        show()

        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithContentDescription("Page 2").assertIsDisplayed()
        compose.runOnIdle { assertThat(shownPages).containsExactly(0, 1).inOrder() }
    }

    @Test
    fun `a tap shows the title and the page, and the next one hides them`() {
        show(startPage = 4)
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()

        tap()
        compose.onNodeWithText("The Space Duck").assertIsDisplayed()
        compose.onNodeWithText("5 / 10").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        assertThat(isLeft).isTrue()

        tap()
        compose.onNodeWithText("The Space Duck").assertDoesNotExist()
    }

    @Test
    fun `a page that can't be drawn can be tried again`() {
        problem = DataError.File.Damaged
        show(pageCount = 1)
        compose.onNodeWithContentDescription("Page 1").assertDoesNotExist()

        problem = null
        compose.onNodeWithText("Retry").performClick()

        compose.onNodeWithContentDescription("Page 1").assertIsDisplayed()
    }

    /** Waits, because it could still become a double tap. */
    private fun tap() {
        compose.onRoot().performTouchInput {
            down(center)
            up()
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun show(startPage: Int = 0, pageCount: Int = 10) = compose.setContent {
        PekTheme {
            Box {
                OpenPdf(
                    title = "The Space Duck",
                    pageCount = pageCount,
                    startPage = startPage,
                    draw = ::draw,
                    onBackClick = { isLeft = true },
                    onPageShown = { shownPages += it },
                )
            }
        }
    }

    private suspend fun draw(index: Int, width: Int): PekResult<Bitmap> {
        check(index >= 0)
        widths += width
        return problem?.let { PekResult.Failure(it) }
            ?: PekResult.Success(Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888))
    }
}
