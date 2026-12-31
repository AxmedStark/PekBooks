package az.pekstudios.pekbooks.feature.reader

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.shared.publication.Link

/** The pages that are on the screen, so that other parts of the reader can turn them. */
@Stable
internal class BookPagesState {
    internal var navigator: EpubNavigatorFragment? by mutableStateOf(null)

    fun open(link: Link) {
        navigator?.go(link, animated = false)
    }
}
