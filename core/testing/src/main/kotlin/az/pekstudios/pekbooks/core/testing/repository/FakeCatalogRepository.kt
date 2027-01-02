package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.CatalogRepository
import az.pekstudios.pekbooks.core.model.CatalogPage
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.delay

class FakeCatalogRepository : CatalogRepository {

    /** What each page answers, for every text. */
    val pages = mutableMapOf<Int, PekResult<CatalogPage>>()

    /** The text and the page of every search. */
    val searches = mutableListOf<Pair<String, Int>>()

    /** How long an answer takes. */
    var answerMs = 0L

    override suspend fun search(text: String, page: Int): PekResult<CatalogPage> {
        searches += text to page
        delay(answerMs)
        return pages[page] ?: PekResult.Success(CatalogPage())
    }
}
