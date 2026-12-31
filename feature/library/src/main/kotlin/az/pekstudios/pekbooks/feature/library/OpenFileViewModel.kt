package az.pekstudios.pekbooks.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Without a book and without an error it is still copying. */
data class OpenFileUiState(val bookId: BookId? = null, val error: DataError? = null)

/** Copies a file from another app into PekBooks, so that it can be read later too. */
@HiltViewModel
class OpenFileViewModel @Inject constructor(private val bookRepository: BookRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(OpenFileUiState())
    val uiState: StateFlow<OpenFileUiState> = _uiState.asStateFlow()

    private var address: String? = null

    /** Leaving the screen stops the copying. */
    fun open(address: String) {
        if (address == this.address) return
        this.address = address
        copy(address)
    }

    fun retry() {
        address?.let(::copy)
    }

    private fun copy(address: String) {
        _uiState.value = OpenFileUiState()
        viewModelScope.launch {
            _uiState.value = when (val result = bookRepository.add(address)) {
                is PekResult.Success -> OpenFileUiState(bookId = result.data)
                is PekResult.Failure -> OpenFileUiState(error = result.error)
            }
        }
    }
}
