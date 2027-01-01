package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModelStore
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.Bookmark
import az.pekstudios.pekbooks.core.testing.repository.FakeBookmarkRepository
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookmarksViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeBookmarkRepository()
    private val viewModel by lazy { BookmarksViewModel(repository, CoroutineScope(mainDispatcherRule.dispatcher)) }

    @Test
    fun `a page is marked, and the next tap takes the mark off`() {
        viewModel.open(BOOK)

        viewModel.toggle(PAGE)
        assertThat(viewModel.bookmarks.value).containsExactly(PAGE)

        viewModel.toggle(PAGE)
        assertThat(viewModel.bookmarks.value).isEmpty()
    }

    @Test
    fun `a bookmark can be removed from another page`() {
        viewModel.open(BOOK)
        viewModel.toggle(PAGE)
        viewModel.toggle(OTHER_PAGE)

        viewModel.remove(PAGE)

        assertThat(viewModel.bookmarks.value).containsExactly(OTHER_PAGE)
    }

    @Test
    fun `another book has other bookmarks`() {
        viewModel.open(BOOK)
        viewModel.toggle(PAGE)

        viewModel.open(BookId("copy:2"))
        assertThat(viewModel.bookmarks.value).isEmpty()

        viewModel.open(BOOK)
        assertThat(viewModel.bookmarks.value).containsExactly(PAGE)
    }

    /** Whoever marks a page and leaves the book at once still finds the bookmark later. */
    @Test
    fun `a bookmark is saved although the screen is gone`() {
        val store = ViewModelStore().apply { put("bookmarks", viewModel) }
        viewModel.open(BOOK)
        store.clear()

        viewModel.toggle(PAGE)

        assertThat(repository.bookmarks.value[BOOK]).containsExactly(PAGE)
    }

    /** Readium counts a little differently after the page was left and opened again. */
    @Test
    fun `the same page is known again, with other details`() {
        val again = bookmarkAt("2.xhtml", progression = 0.200001, title = null)

        assertThat(again.isSamePageAs(PAGE)).isTrue()
        assertThat(again.isSamePageAs(OTHER_PAGE)).isFalse()
        assertThat(bookmarkAt("3.xhtml", progression = 0.2).isSamePageAs(PAGE)).isFalse()
    }

    @Test
    fun `a PDF is marked by its page`() {
        assertThat(pdfPage(3).isSamePageAs(pdfPage(3))).isTrue()
        assertThat(pdfPage(3).isSamePageAs(pdfPage(4))).isFalse()
    }

    @Test
    fun `a text is marked with its place, chapter and progress`() {
        val book = BookFile.Text(Publication(Manifest(metadata = Metadata())))
        val place = placeAt("2.xhtml", progression = 0.2, title = "The egg")

        val bookmark = checkNotNull(ReaderUiState(book, place = place).currentBookmark())

        assertThat(bookmark.toLocator()).isEqualTo(place)
        assertThat(bookmark.title).isEqualTo("The egg")
        assertThat(bookmark.progress).isEqualTo(0.6)
        assertThat(ReaderUiState(book, place = null).currentBookmark()).isNull()
        assertThat(ReaderUiState().currentBookmark()).isNull()
    }

    private companion object {
        val BOOK = BookId("copy:1")
        val PAGE = bookmarkAt("2.xhtml", progression = 0.2)
        val OTHER_PAGE = bookmarkAt("2.xhtml", progression = 0.21)

        fun pdfPage(page: Int) = Bookmark("$page", title = null, progress = 0.5)

        fun bookmarkAt(file: String, progression: Double, title: String? = "The egg") =
            Bookmark(placeAt(file, progression, title).toJSON().toString(), title, progress = 0.6)

        fun placeAt(file: String, progression: Double, title: String?) = Locator(
            checkNotNull(Url(file)),
            MediaType.XHTML,
            title,
            locations = Locator.Locations(progression = progression, totalProgression = 0.6),
        )
    }
}
