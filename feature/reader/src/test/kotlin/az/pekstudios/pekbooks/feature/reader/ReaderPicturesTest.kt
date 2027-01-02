package az.pekstudios.pekbooks.feature.reader

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the reader with its saved pictures. The text of the book is not in them, Readium shows it in a web view. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class ReaderPicturesTest {

    @Test
    fun `an open book`() = captureRoboImage("src/test/pictures/reader.png") { ReaderPreview() }

    @Test
    fun `the contents list`() = captureRoboImage("src/test/pictures/contents.png") { ContentsListPreview() }

    @Test
    fun `the bookmarks`() = captureRoboImage("src/test/pictures/bookmarks.png") { BookmarksListPreview() }

    @Test
    fun `the places that were found`() = captureRoboImage("src/test/pictures/search.png") { SearchListPreview() }

    @Test
    fun `how the text looks`() = captureRoboImage("src/test/pictures/look.png") { LookPanelPreview() }

    @Test
    fun `how a text file looks`() = captureRoboImage("src/test/pictures/look_text.png") { LookPanelOfTextPreview() }

    @Test
    fun `a book that can't be opened`() =
        captureRoboImage("src/test/pictures/reader_error.png") { ReaderErrorPreview() }
}
