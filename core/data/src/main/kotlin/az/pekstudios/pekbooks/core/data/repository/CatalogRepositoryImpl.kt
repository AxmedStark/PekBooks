package az.pekstudios.pekbooks.core.data.repository

import az.pekstudios.pekbooks.core.domain.repository.CatalogRepository
import az.pekstudios.pekbooks.core.domain.repository.CatalogRepository.Companion.SHORTEST_SEARCH
import az.pekstudios.pekbooks.core.model.CatalogBook
import az.pekstudios.pekbooks.core.model.CatalogBookId
import az.pekstudios.pekbooks.core.model.CatalogPage
import az.pekstudios.pekbooks.core.network.remote.FoundBookDto
import az.pekstudios.pekbooks.core.network.remote.FoundBooksDto
import az.pekstudios.pekbooks.core.network.remote.OpenLibraryApi
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.network.runCatchingData
import javax.inject.Inject

internal class CatalogRepositoryImpl @Inject constructor(private val api: OpenLibraryApi) : CatalogRepository {

    override suspend fun search(text: String, page: Int): PekResult<CatalogPage> {
        val words = text.trim()
        if (words.length < SHORTEST_SEARCH) return PekResult.Success(CatalogPage())
        return runCatchingData("Book search") { api.search(words, page).toPage() }
    }
}

private fun FoundBooksDto.toPage(): CatalogPage {
    val found = books.orEmpty()
    return CatalogPage(
        books = found.mapNotNull { it?.toBook() }.distinctBy { it.id },
        // An empty page is the last one, whatever the numbers say, or the app would ask for ever.
        hasMore = found.isNotEmpty() && (start ?: 0) + found.size < (count ?: 0),
    )
}

/** Readers of Open Library write this, so anything can be missing. Null without a title or a usable id. */
private fun FoundBookDto.toBook(): CatalogBook? {
    val id = key?.let(WORK_KEY::matchEntire)?.groupValues?.get(1)
    val name = title?.trim().orEmpty()
    if (id == null || name.isEmpty()) return null
    return CatalogBook(
        id = CatalogBookId(id),
        title = name,
        authors = authors.orEmpty().mapNotNull { it?.trim() }.filter { it.isNotEmpty() },
        year = year,
        cover = cover?.takeIf { it > 0 }?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" },
    )
}

/** The id becomes a part of an address later, so nothing else may be in it. */
private val WORK_KEY = Regex("/works/(OL[0-9]+W)")
