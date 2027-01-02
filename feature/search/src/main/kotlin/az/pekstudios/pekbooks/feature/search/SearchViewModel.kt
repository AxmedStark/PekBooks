package az.pekstudios.pekbooks.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.domain.repository.CatalogRepository
import az.pekstudios.pekbooks.core.domain.repository.CatalogRepository.Companion.SHORTEST_SEARCH
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class SearchViewModel @Inject constructor(private val repository: CatalogRepository) : ViewModel() {

    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()

    private val retries = MutableStateFlow(0)

    /** One wish is enough, however often the end of the list is reached. */
    private val moreWishes = Channel<Unit>(Channel.CONFLATED)

    /**
     * A new text cancels the search before it, so a slow old answer never replaces a newer one.
     * Kept for as long as the screen exists: asking again would be slow, and lose the place in the list.
     */
    val uiState: StateFlow<SearchUiState> = _text
        .debounce(DEBOUNCE_MS)
        .map { it.trim() }
        .distinctUntilChanged()
        .combine(retries) { text, _ -> text }
        .flatMapLatest { if (it.length < SHORTEST_SEARCH) flowOf(SearchUiState.Idle) else search(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, SearchUiState.Idle)

    fun onTextChange(text: String) {
        _text.value = text
    }

    /** Sends the same text again. Setting it again would do nothing, because it did not change. */
    fun retry() = retries.update { it + 1 }

    fun loadMore() {
        moreWishes.trySend(Unit)
    }

    private fun search(text: String): Flow<SearchUiState> = flow {
        emit(SearchUiState.Loading)
        when (val result = repository.search(text)) {
            is PekResult.Failure -> emit(SearchUiState.Failed(result.error))

            is PekResult.Success -> {
                val (books, hasMore) = result.data
                if (books.isEmpty() && !hasMore) {
                    emit(SearchUiState.Nothing(text))
                } else {
                    emitPages(text, SearchUiState.Found(books, hasMore))
                }
            }
        }
    }

    private suspend fun FlowCollector<SearchUiState>.emitPages(text: String, first: SearchUiState.Found) {
        // Left over from the search before.
        moreWishes.tryReceive()
        var found = first
        emit(found)
        while (found.hasMore) {
            moreWishes.receive()
            // The circle turns again instead of the error.
            if (found.moreError != null) emit(found.copy(moreError = null))
            found = found.withNextPage(text)
            // The end of the list was reached again meanwhile. After an error only a tap may ask again.
            moreWishes.tryReceive()
            emit(found)
        }
    }

    private suspend fun SearchUiState.Found.withNextPage(text: String): SearchUiState.Found =
        when (val result = repository.search(text, page + 1)) {
            is PekResult.Failure -> copy(moreError = result.error)

            is PekResult.Success -> SearchUiState.Found(
                // The order can change between two pages, so a book can come again.
                books = (books + result.data.books).distinctBy { it.id },
                hasMore = result.data.hasMore,
                page = page + 1,
            )
        }

    private companion object {
        const val DEBOUNCE_MS = 600L
    }
}
