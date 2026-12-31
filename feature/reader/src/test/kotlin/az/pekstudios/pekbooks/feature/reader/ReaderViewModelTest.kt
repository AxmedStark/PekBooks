package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModelStore
import az.pekstudios.pekbooks.core.book.BookFileOpener
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.pekbooks.core.model.ReadingPlace
import az.pekstudios.pekbooks.core.testing.epubWith
import az.pekstudios.pekbooks.core.testing.repository.FakeBookRepository
import az.pekstudios.pekbooks.core.testing.repository.FakeReadingLookRepository
import az.pekstudios.pekbooks.core.testing.repository.FakeReadingPlaceRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReaderViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val books = FakeBookRepository()
    private val places = FakeReadingPlaceRepository()
    private val looks = FakeReadingLookRepository()
    private val viewModel by lazy {
        ReaderViewModel(books, places, looks, BookFileOpener(), CoroutineScope(mainDispatcherRule.dispatcher))
    }

    @Test
    fun `a new book opens at its start`() {
        addBook()

        viewModel.open(BOOK)

        val state = loaded()
        assertThat(state.book?.metadata?.title).isEqualTo("Duck")
        assertThat(state.place).isNull()
    }

    @Test
    fun `a book opens where the user stopped`() {
        addBook()
        places.places[BOOK] = ReadingPlace(PLACE.toJSON().toString(), progress = 0.6)

        viewModel.open(BOOK)

        assertThat(loaded().place).isEqualTo(PLACE)
    }

    /** Another version of the app could have written it. */
    @Test
    fun `a place that nobody understands opens the start of the book`() {
        addBook()
        places.places[BOOK] = ReadingPlace("no place", progress = null)

        viewModel.open(BOOK)

        assertThat(loaded().book).isNotNull()
        assertThat(loaded().place).isNull()
    }

    @Test
    fun `every place the user reaches is remembered`() {
        addBook()
        viewModel.open(BOOK)
        loaded()

        viewModel.onPlaceChange(PLACE)

        assertThat(viewModel.uiState.value.place).isEqualTo(PLACE)
        val saved = checkNotNull(places.places[BOOK])
        assertThat(saved.progress).isEqualTo(0.6)
        assertThat(Locator.fromJSON(JSONObject(saved.position))).isEqualTo(PLACE)
    }

    @Test
    fun `a book opens in the look the user chose before`() {
        addBook()
        looks.look.value = LOOK

        viewModel.open(BOOK)

        assertThat(loaded().look).isEqualTo(LOOK)
    }

    @Test
    fun `a new look shows at once and is remembered`() {
        addBook()
        viewModel.open(BOOK)
        val book = loaded().book

        viewModel.onLookChange(LOOK)

        assertThat(viewModel.uiState.value.look).isEqualTo(LOOK)
        assertThat(viewModel.uiState.value.book).isSameInstanceAs(book)
        assertThat(looks.look.value).isEqualTo(LOOK)
    }

    @Test
    fun `a book that can't be opened says why, and can be tried again`() {
        viewModel.open(BOOK)
        assertThat(loaded()).isEqualTo(ReaderUiState(error = DataError.File.Unavailable))

        addBook()
        viewModel.retry()

        assertThat(loaded().book?.metadata?.title).isEqualTo("Duck")
    }

    /** The screen asks again after the phone is turned. */
    @Test
    fun `the same book is opened only once`() {
        addBook()
        viewModel.open(BOOK)
        val first = loaded().book

        viewModel.open(BOOK)

        assertThat(viewModel.uiState.value.book).isSameInstanceAs(first)
    }

    @Test
    fun `leaving closes the file of the book`() {
        addBook()
        val store = ViewModelStore().apply { put("reader", viewModel) }
        viewModel.open(BOOK)
        val book = checkNotNull(loaded().book)
        val page = checkNotNull(Url("2.xhtml"))
        assertThat(runBlocking { book.get(page)?.read()?.isSuccess }).isTrue()

        store.clear()

        assertThat(runBlocking { book.get(page)?.read()?.isSuccess }).isNotEqualTo(true)
    }

    private fun addBook() {
        books.files[BOOK] = folder.newFile().apply { writeBytes(epubWith("Duck")) }
    }

    /** The book is opened on another thread. */
    private fun loaded(): ReaderUiState = runBlocking {
        withTimeout(10_000) { viewModel.uiState.first { it.book != null || it.error != null } }
    }

    private companion object {
        val BOOK = BookId("copy:1")
        val LOOK = ReadingLook(textSize = 150)
        val PLACE = Locator(
            checkNotNull(Url("2.xhtml")),
            MediaType.XHTML,
            locations = Locator.Locations(progression = 0.2, totalProgression = 0.6),
        )
    }
}
