package az.pekstudios.pekbooks.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
class HomeViewModel @Inject constructor(private val bookRepository: BookRepository) : ViewModel() {

    /** Null until the list is read from the phone. */
    val books: StateFlow<List<Book>?> =
        bookRepository.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun remove(id: BookId) {
        viewModelScope.launch { bookRepository.remove(id) }
    }
}
