package az.pekstudios.pekbooks.feature.reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commitNow
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LockedWebViewsTest {

    @Test
    fun `the pages of a book get no internet and no files`() {
        val activity = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()
        val pages = PagesFragment()

        activity.supportFragmentManager.registerFragmentLifecycleCallbacks(LockedWebViews, true)
        activity.supportFragmentManager.commitNow { add(android.R.id.content, pages) }

        val settings = pages.webView.settings
        assertThat(settings.blockNetworkLoads).isTrue()
        assertThat(settings.allowFileAccess).isFalse()
        assertThat(settings.allowContentAccess).isFalse()
        assertThat(settings.domStorageEnabled).isFalse()
    }

    /** Readium puts its web views into other views. */
    class PagesFragment : Fragment() {
        lateinit var webView: WebView

        override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
            FrameLayout(requireContext()).apply {
                webView = WebView(context).apply {
                    settings.allowFileAccess = true
                    settings.domStorageEnabled = true
                }
                addView(FrameLayout(context).apply { addView(webView) })
            }
    }
}
