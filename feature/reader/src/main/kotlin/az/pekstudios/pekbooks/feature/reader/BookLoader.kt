package az.pekstudios.pekbooks.feature.reader

import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.book.BookOpener
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingLookRepository
import az.pekstudios.pekbooks.core.domain.repository.ReadingPlaceRepository
import az.pekstudios.pekbooks.core.domain.repository.TextAlphabetRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingPlace
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.services.locateProgression
import javax.inject.Inject

/** Opens a book together with everything that the user left in it. */
class BookLoader @Inject constructor(
    private val bookRepository: BookRepository,
    private val placeRepository: ReadingPlaceRepository,
    private val lookRepository: ReadingLookRepository,
    private val alphabetRepository: TextAlphabetRepository,
    private val bookOpener: BookOpener,
) {

    /** The look is there from the start, or the book would open in one look and jump to another. */
    suspend fun open(id: BookId): ReaderUiState {
        val alphabet = alphabetRepository.find(id)
        return when (val opened = open(id, alphabet)) {
            is PekResult.Success -> stateOf(id, opened.data, alphabet)
            is PekResult.Failure -> ReaderUiState(alphabet = alphabet, error = opened.error)
        }
    }

    /**
     * Opens the book of [state] again, in the alphabet of [state]. With other letters the app finds other
     * chapters, so the old place may not exist any more, and only how far it was in the book helps.
     */
    suspend fun reopen(id: BookId, state: ReaderUiState): ReaderUiState = when (val opened = open(id, state.alphabet)) {
        is PekResult.Success -> {
            val progress = state.place?.locations?.totalProgression
            val text = opened.data as? BookFile.Text
            val place = withContext(Dispatchers.Default) {
                progress?.let { text?.publication?.locateProgression(it) }
            }
            state.copy(book = opened.data, place = place)
        }

        is PekResult.Failure -> ReaderUiState(alphabet = state.alphabet, error = opened.error)
    }

    private suspend fun open(id: BookId, alphabet: TextAlphabet?): PekResult<BookFile> =
        bookRepository.file(id).flatMap { bookOpener.open(it, alphabet) }

    private suspend fun stateOf(id: BookId, book: BookFile, alphabet: TextAlphabet?): ReaderUiState {
        val title = bookRepository.all.first().find { it.id == id }?.title.orEmpty()
        val place = placeRepository.find(id)
        val state = ReaderUiState(book, title, look = lookRepository.look.first(), alphabet = alphabet)
        return when (book) {
            is BookFile.Text -> state.copy(place = place?.position?.toLocator())
            is BookFile.Pdf -> state.copy(page = place.toPage(book.pages.pageCount))
        }
    }
}

private fun ReadingPlace?.toPage(pageCount: Int): Int = (this?.position?.toIntOrNull() ?: 0).coerceIn(0, pageCount - 1)
