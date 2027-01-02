package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.CatalogPage
import az.pekstudios.platform.common.PekResult

/** Information about almost every book there is. Needs the internet. */
interface CatalogRepository {

    /**
     * Finds books by their title, author or ISBN. Shorter texts than [SHORTEST_SEARCH] find nothing.
     * The pages are counted from 1.
     */
    suspend fun search(text: String, page: Int = 1): PekResult<CatalogPage>

    companion object {
        const val SHORTEST_SEARCH = 3
    }
}
