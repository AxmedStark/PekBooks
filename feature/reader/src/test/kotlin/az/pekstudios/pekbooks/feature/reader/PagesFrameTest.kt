package az.pekstudios.pekbooks.feature.reader

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PagesFrameTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a page that gives the touch back still gets the whole swipe`() {
        assertThat(touchesOf(::PagesFrame).last()).isEqualTo(MotionEvent.ACTION_UP)
    }

    /** When this fails, Compose no longer cancels the touch and [PagesFrame] can go. */
    @Test
    fun `without the frame the swipe is cancelled`() {
        assertThat(touchesOf(::FrameLayout).last()).isEqualTo(MotionEvent.ACTION_CANCEL)
    }

    private fun touchesOf(frame: (Context) -> FrameLayout): List<Int> {
        val page = mutableListOf<Int>()
        compose.setContent {
            AndroidView(
                factory = { context -> frame(context).apply { addView(Page(context, page)) } },
                modifier = Modifier.size(200.dp).testTag("pages"),
            )
        }
        compose.onNodeWithTag("pages").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        return page
    }

    /** Does what a page with a fixed layout does in Readium. */
    @SuppressLint("ViewConstructor")
    private class Page(context: Context, private val touches: MutableList<Int>) : View(context) {

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            touches += event.actionMasked
            parent.requestDisallowInterceptTouchEvent(event.actionMasked == MotionEvent.ACTION_DOWN)
            return true
        }
    }
}
