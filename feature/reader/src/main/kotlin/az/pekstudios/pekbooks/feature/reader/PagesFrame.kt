package az.pekstudios.pekbooks.feature.reader

import android.content.Context
import android.widget.FrameLayout

/**
 * Lets a swipe turn the page of a book with a fixed layout.
 *
 * Readium takes a touch for itself and gives it back in the middle of a swipe, so that its pager can
 * have it. Compose would cancel the touch at that moment. Nothing around the pages needs it, so
 * Compose doesn't have to know.
 */
internal class PagesFrame(context: Context) : FrameLayout(context) {

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept) super.requestDisallowInterceptTouchEvent(true)
    }
}
