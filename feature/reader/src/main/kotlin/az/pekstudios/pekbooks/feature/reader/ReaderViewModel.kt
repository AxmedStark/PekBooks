package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.book.BookOpener
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingLookRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingPlaceRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.pekbooks.core.model.ReadingPlace
import az.pekstudios.platform.common.ApplicationScope
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator
import javax.inject.Inject

/** Without a book and without an error it is still loading. */
data class ReaderUiState(
    val book: BookFile? = null,
    /** As the list of books has it. */
    val title: String = "",
    /** Where the user is, also after the phone was turned. Null at the start of a new book. */
    val place: Locator? = null,
    /** The same for a PDF, whose places are its pages. Counted from 0. */
    val page: Int = 0,
    val look: ReadingLook = ReadingLook(),
    val error: DataError? = null,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val placeRepository: ReadingPlaceRepository,
    private val lookRepository: ReadingLookRepository,
    private val bookOpener: BookOpener,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private var bookId: BookId? = null
    private var isLeft = false

    fun open(id: BookId) {
        if (id == bookId) return
        bookId = id
        load(id)
    }

    fun retry() {
        bookId?.let(::load)
    }

    /** Not in the scope of this screen: the last place has to be saved even when the user leaves right after it. */
    fun onPlaceChange(place: Locator) {
        val id = bookId ?: return
        if (place == _uiState.value.place) return
        _uiState.update { it.copy(place = place) }
        save(id, ReadingPlace(place.toJSON().toString(), place.locations.totalProgression))
    }

    /** The same for a PDF. */
    fun onPageShown(page: Int) {
        val id = bookId ?: return
        val pdf = _uiState.value.book as? BookFile.Pdf
        if (pdf == null || page == _uiState.value.page) return
        _uiState.update { it.copy(page = page) }
        save(id, ReadingPlace(page.toString(), progress = (page + 1.0) / pdf.pages.pageCount))
    }

    /** The book shows it at once. Saving can wait. */
    fun onLookChange(look: ReadingLook) {
        _uiState.update { it.copy(look = look) }
        // The newest look and not this one, because after quick taps the jobs can run in any order.
        applicationScope.launch { lookRepository.save(_uiState.value.look) }
    }

    override fun onCleared() {
        isLeft = true
        _uiState.value.book?.let(::close)
    }

    private fun save(id: BookId, place: ReadingPlace) {
        applicationScope.launch { placeRepository.save(id, place) }
    }

    private fun load(id: BookId) {
        _uiState.value = ReaderUiState()
        viewModelScope.launch {
            // Whoever leaves in the middle must not leave an open file behind.
            withContext(NonCancellable) {
                when (val book = bookRepository.file(id).flatMap { bookOpener.open(it) }) {
                    is PekResult.Success -> show(id, book.data)
                    is PekResult.Failure -> _uiState.value = ReaderUiState(error = book.error)
                }
            }
        }
    }

    /** The look comes first, or the book would open in one look and jump to another. */
    private suspend fun show(id: BookId, book: BookFile) {
        val title = bookRepository.all.first().find { it.id == id }?.title.orEmpty()
        val look = lookRepository.look.first()
        val place = placeRepository.find(id)
        val state = when (book) {
            is BookFile.Text -> ReaderUiState(book, title, place = place?.toLocator(), look = look)
            is BookFile.Pdf -> ReaderUiState(book, title, page = place.toPage(book.pages.pageCount), look = look)
        }
        if (isLeft) close(book) else _uiState.value = state
    }

    private fun close(book: BookFile) {
        applicationScope.launch { book.close() }
    }
}

private fun ReadingPlace?.toPage(pageCount: Int): Int = (this?.position?.toIntOrNull() ?: 0).coerceIn(0, pageCount - 1)

/** Null, the start of the book, for a place that another version of the app wrote differently. */
private fun ReadingPlace.toLocator(): Locator? = try {
    Locator.fromJSON(JSONObject(position))
} catch (_: JSONException) {
    null
}
