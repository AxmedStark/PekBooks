package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.book.BookFileOpener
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
import org.readium.r2.shared.publication.Publication
import javax.inject.Inject

/** Without a book and without an error it is still loading. */
data class ReaderUiState(
    val book: Publication? = null,
    /** Where the user is, also after the phone was turned. Null at the start of a new book. */
    val place: Locator? = null,
    val look: ReadingLook = ReadingLook(),
    val error: DataError? = null,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val placeRepository: ReadingPlaceRepository,
    private val lookRepository: ReadingLookRepository,
    private val bookFileOpener: BookFileOpener,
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
        applicationScope.launch {
            placeRepository.save(id, ReadingPlace(place.toJSON().toString(), place.locations.totalProgression))
        }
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

    private fun load(id: BookId) {
        _uiState.value = ReaderUiState()
        viewModelScope.launch {
            // Whoever leaves in the middle must not leave an open file behind.
            withContext(NonCancellable) {
                when (val book = bookRepository.file(id).flatMap { bookFileOpener.open(it) }) {
                    is PekResult.Success -> show(book.data, placeRepository.find(id))
                    is PekResult.Failure -> _uiState.value = ReaderUiState(error = book.error)
                }
            }
        }
    }

    /** The look comes first, or the book would open in one look and jump to another. */
    private suspend fun show(book: Publication, place: ReadingPlace?) {
        val look = lookRepository.look.first()
        if (isLeft) close(book) else _uiState.value = ReaderUiState(book, place?.toLocator(), look)
    }

    private fun close(book: Publication) {
        applicationScope.launch { book.close() }
    }

    /** Null, the start of the book, for a place that another version of the app wrote differently. */
    private fun ReadingPlace.toLocator(): Locator? = try {
        Locator.fromJSON(JSONObject(position))
    } catch (_: JSONException) {
        null
    }
}
