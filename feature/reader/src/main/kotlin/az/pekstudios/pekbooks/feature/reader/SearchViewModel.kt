package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.book.find
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import javax.inject.Inject

/** With more places nobody would look through the list. A single letter has tens of thousands in a novel. */
internal const val MAX_FOUND = 500

data class SearchUiState(
    /** What was searched for. Empty before the first search. */
    val text: String = "",
    val found: List<Locator> = emptyList(),
    val isSearching: Boolean = false,
)

/** Keeps the places that were found, so that the user can look at one after another. */
@HiltViewModel
class SearchViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var search: Job? = null

    /** With no text it only forgets the last search. */
    fun search(book: Publication, text: String) {
        search?.cancel()
        val words = text.trim()
        _uiState.value = SearchUiState(words, isSearching = words.isNotEmpty())
        if (words.isEmpty()) return
        search = viewModelScope.launch {
            book.find(words)
                .takeWhile { places ->
                    val found = (_uiState.value.found + places).take(MAX_FOUND)
                    _uiState.update { it.copy(found = found) }
                    found.size < MAX_FOUND
                }
                .collect {}
            _uiState.update { it.copy(isSearching = false) }
        }
    }
}
