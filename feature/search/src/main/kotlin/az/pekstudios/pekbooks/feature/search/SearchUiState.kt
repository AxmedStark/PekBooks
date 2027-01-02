package az.pekstudios.pekbooks.feature.search

import az.pekstudios.pekbooks.core.model.CatalogBook
import az.pekstudios.platform.common.DataError

internal sealed interface SearchUiState {

    /** The text is too short to search for it. */
    data object Idle : SearchUiState

    data object Loading : SearchUiState

    /** The books of all pages up to [page]. */
    data class Found(
        val books: List<CatalogBook>,
        val hasMore: Boolean = false,
        val page: Int = 1,
        /** Why the next page did not come. */
        val moreError: DataError? = null,
    ) : SearchUiState

    data class Nothing(val text: String) : SearchUiState

    data class Failed(val error: DataError) : SearchUiState
}
