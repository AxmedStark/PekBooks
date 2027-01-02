package az.pekstudios.pekbooks.feature.reader

import android.app.Application
import android.graphics.Color
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.book.BookFileOpener
import az.pekstudios.pekbooks.core.book.BookOpener
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.pekbooks.core.model.ReadingPlace
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.pekbooks.core.testing.TEST_PDF
import az.pekstudios.pekbooks.core.testing.drawPdfs
import az.pekstudios.pekbooks.core.testing.epubWith
import az.pekstudios.pekbooks.core.testing.openPdfs
import az.pekstudios.pekbooks.core.testing.repository.FakeBookRepository
import az.pekstudios.pekbooks.core.testing.repository.FakeReadingLookRepository
import az.pekstudios.pekbooks.core.testing.repository.FakeReadingPlaceRepository
import az.pekstudios.pekbooks.core.testing.repository.FakeTextAlphabetRepository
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
    private val alphabets = FakeTextAlphabetRepository()
    private val opener = BookOpener(ApplicationProvider.getApplicationContext<Application>(), BookFileOpener())
    private val viewModel by lazy {
        val loader = BookLoader(books, places, looks, alphabets, opener)
        ReaderViewModel(loader, places, looks, alphabets, CoroutineScope(mainDispatcherRule.dispatcher))
    }

    @Test
    fun `a new book opens at its start`() {
        addBook()

        viewModel.open(BOOK)

        val state = loaded()
        assertThat(state.textTitle).isEqualTo("Duck")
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

        assertThat(loaded().textTitle).isEqualTo("Duck")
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
        val book = (loaded().book as BookFile.Text).publication
        val page = checkNotNull(Url("2.xhtml"))
        assertThat(runBlocking { book.get(page)?.read()?.isSuccess }).isTrue()

        store.clear()

        assertThat(runBlocking { book.get(page)?.read()?.isSuccess }).isNotEqualTo(true)
    }

    @Test
    fun `a new PDF opens at its first page, with the title of the list`() {
        addPdf()

        viewModel.open(BOOK)

        assertThat((loaded().book as BookFile.Pdf).pages.pageCount).isEqualTo(4)
        assertThat(loaded().page).isEqualTo(0)
        assertThat(loaded().title).isEqualTo("Duck")
    }

    @Test
    fun `every page of a PDF is remembered, and it opens there again`() {
        addPdf()
        viewModel.open(BOOK)
        loaded()

        viewModel.onPageShown(0)
        assertThat(places.places).isEmpty()

        viewModel.onPageShown(2)
        assertThat(viewModel.uiState.value.page).isEqualTo(2)
        assertThat(places.places[BOOK]?.progress).isEqualTo(0.75)

        viewModel.retry()
        assertThat(loaded().page).isEqualTo(2)
    }

    /** The place could come from another version of the app. */
    @Test
    fun `a page that the PDF does not have opens the nearest one`() {
        addPdf()
        viewModel.open(BOOK)
        loaded()

        mapOf("99" to 3, "-1" to 0, "no page" to 0).forEach { (position, page) ->
            places.places[BOOK] = ReadingPlace(position, progress = null)
            viewModel.retry()
            assertThat(loaded().page).isEqualTo(page)
        }
    }

    @Test
    fun `leaving closes a PDF`() {
        addPdf()
        val store = ViewModelStore().apply { put("reader", viewModel) }
        viewModel.open(BOOK)
        loaded()
        assertThat(openPdfs()).isEqualTo(1)

        store.clear()

        assertThat(openPdfs()).isEqualTo(0)
    }

    @Test
    fun `a text file opens in the alphabet that was chosen before`() {
        addText()
        alphabets.alphabets[BOOK] = TextAlphabet.CYRILLIC_WINDOWS

        viewModel.open(BOOK)

        assertThat(loaded().alphabet).isEqualTo(TextAlphabet.CYRILLIC_WINDOWS)
        assertThat(loaded().firstPage()).contains("Утка")
    }

    @Test
    fun `another alphabet shows at once and is remembered`() {
        addText()
        viewModel.open(BOOK)
        val before = loaded()
        assertThat(before.alphabet).isNull()
        assertThat(before.firstPage()).doesNotContain("Утка")

        viewModel.onAlphabetChange(TextAlphabet.CYRILLIC_WINDOWS)
        // The old pages stay until the new ones are there, or the panel with the choice would close.
        assertThat(viewModel.uiState.value.book).isNotNull()
        assertThat(viewModel.uiState.value.alphabet).isEqualTo(TextAlphabet.CYRILLIC_WINDOWS)

        assertThat(loadedAfter(before).firstPage()).contains("Утка")
        assertThat(alphabets.alphabets[BOOK]).isEqualTo(TextAlphabet.CYRILLIC_WINDOWS)
    }

    /** With other letters the app finds other chapters, so the same page can have another number. */
    @Test
    fun `another alphabet stays near the place in the book`() {
        addText()
        viewModel.open(BOOK)
        val before = loaded()
        val oldPages = (before.book as BookFile.Text).publication.readingOrder.size
        viewModel.onPlaceChange(
            Locator(
                checkNotNull(Url("0.xhtml")),
                MediaType.XHTML,
                locations = Locator.Locations(progression = 0.5, totalProgression = 0.5),
            ),
        )

        viewModel.onAlphabetChange(TextAlphabet.CYRILLIC_WINDOWS)

        val after = loadedAfter(before)
        assertThat((after.book as BookFile.Text).publication.readingOrder.size).isGreaterThan(oldPages)
        assertThat(after.place?.locations?.totalProgression).isWithin(0.1).of(0.5)
        assertThat(after.place?.href.toString()).isNotEqualTo("0.xhtml")
        assertThat(places.places[BOOK]?.position).isEqualTo(after.place?.toJSON().toString())
    }

    @Test
    fun `after quick choices the last one counts`() {
        addText()
        viewModel.open(BOOK)
        val before = loaded()

        viewModel.onAlphabetChange(TextAlphabet.CYRILLIC_DOS)
        viewModel.onAlphabetChange(TextAlphabet.CYRILLIC_KOI8)
        viewModel.onAlphabetChange(TextAlphabet.CYRILLIC_WINDOWS)

        assertThat(loadedAfter(before).firstPage()).contains("Утка")
        assertThat(alphabets.alphabets[BOOK]).isEqualTo(TextAlphabet.CYRILLIC_WINDOWS)
    }

    @Test
    fun `a file that is gone says so when the alphabet changes`() {
        addText()
        viewModel.open(BOOK)
        loaded()
        books.files.remove(BOOK)

        viewModel.onAlphabetChange(TextAlphabet.CYRILLIC_WINDOWS)

        val state = runBlocking { withTimeout(10_000) { viewModel.uiState.first { it.error != null } } }
        assertThat(state.error).isEqualTo(DataError.File.Unavailable)
        assertThat(state.book).isNull()
    }

    private fun ReaderUiState.firstPage(): String {
        val book = (book as BookFile.Text).publication
        return checkNotNull(runBlocking { book.get(book.readingOrder.first())?.read()?.getOrNull() }).decodeToString()
    }

    private fun loadedAfter(before: ReaderUiState): ReaderUiState = runBlocking {
        withTimeout(10_000) { viewModel.uiState.first { it.book !== before.book } }
    }

    /** Mostly Latin letters, so the app guesses a Western file, and finds no chapters. */
    private fun addText() {
        val text = (1..9).joinToString("\n\n") {
            "Глава $it\n\nУтка said hello to everybody. ${"More words. ".repeat(40)}"
        }
        books.files[BOOK] = folder.newFile().apply { writeBytes(text.toByteArray(charset("windows-1251"))) }
    }

    private val ReaderUiState.textTitle: String? get() = (book as? BookFile.Text)?.publication?.metadata?.title

    private fun addPdf() {
        drawPdfs(Color.RED, Color.GREEN, Color.BLUE, Color.WHITE)
        books.all.value = listOf(Book(BOOK, title = "Duck"))
        books.files[BOOK] = folder.newFile().apply { writeBytes(TEST_PDF) }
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
