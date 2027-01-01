package az.pekstudios.pekbooks.feature.library

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the first screen with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class HomePictureTest {

    @Test
    fun `without books`() = captureRoboImage("src/test/pictures/home.png") { NoBooksPreview() }

    @Test
    fun `with books`() = captureRoboImage("src/test/pictures/books.png") { MyBooksPreview() }

    @Test
    fun `with a folder`() = captureRoboImage("src/test/pictures/folder.png") { FolderPreview() }
}
