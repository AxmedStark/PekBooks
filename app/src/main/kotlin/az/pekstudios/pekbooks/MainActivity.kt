package az.pekstudios.pekbooks

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import az.pekstudios.pekbooks.feature.reader.createWithoutOldReader
import az.pekstudios.platform.ui.theme.PekTheme
import az.pekstudios.platform.ui.theme.drawBehindSystemBars
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        createWithoutOldReader { super.onCreate(savedInstanceState) }
        drawBehindSystemBars()
        setContent {
            PekTheme { PekBooksApp() }
        }
    }

    /**
     * Samsung stops the frames of an app four seconds after it was left. If the app is opened at just that moment,
     * Compose waits forever for a frame that nobody asks for again, and the screen stays empty. So ask for one here.
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.decorView.invalidate()
    }
}
