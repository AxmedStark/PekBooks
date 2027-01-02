package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.domain.repository.ReadingLookRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingPlaceRepository
import az.pekstudios.pekbooks.core.domain.repository.TextAlphabetRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.pekbooks.core.model.ReadingPlace
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.common.ApplicationScope
import az.pekstudios.platform.common.DataError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    /** What the user chose for a text file. Null is the guess of the app. */
    val alphabet: TextAlphabet? = null,
    val error: DataError? = null,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val bookLoader: BookLoader,
    private val placeRepository: ReadingPlaceRepository,
    private val lookRepository: ReadingLookRepository,
    private val alphabetRepository: TextAlphabetRepository,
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
        save(id, place.toReadingPlace())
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

    /** The old pages stay until the new ones are there, so that the panel with the choice stays open. */
    fun onAlphabetChange(alphabet: TextAlphabet?) {
        val id = bookId ?: return
        if (alphabet == _uiState.value.alphabet) return
        _uiState.update { it.copy(alphabet = alphabet) }
        // The newest one, as with the look.
        applicationScope.launch { alphabetRepository.save(id, _uiState.value.alphabet) }
        viewModelScope.launch {
            withContext(NonCancellable) {
                val opened = bookLoader.reopen(id, _uiState.value)
                val old = _uiState.value
                if (isLeft || old.alphabet != opened.alphabet) {
                    opened.book?.let(::close)
                } else {
                    // First, because the new pages report their own places as soon as they are shown.
                    opened.place?.let { save(id, it.toReadingPlace()) }
                    _uiState.value = opened.copy(look = old.look)
                    old.book?.let(::close)
                }
            }
        }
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
                val opened = bookLoader.open(id)
                if (isLeft) opened.book?.let(::close) else _uiState.value = opened
            }
        }
    }

    private fun close(book: BookFile) {
        applicationScope.launch { book.close() }
    }
}

private fun Locator.toReadingPlace() = ReadingPlace(toJSON().toString(), locations.totalProgression)
