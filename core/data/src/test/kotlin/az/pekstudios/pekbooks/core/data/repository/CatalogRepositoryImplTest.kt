package az.pekstudios.pekbooks.core.data.repository

import az.pekstudios.pekbooks.core.model.CatalogBook
import az.pekstudios.pekbooks.core.model.CatalogBookId
import az.pekstudios.pekbooks.core.model.CatalogPage
import az.pekstudios.pekbooks.core.network.remote.FoundBookDto
import az.pekstudios.pekbooks.core.network.remote.FoundBooksDto
import az.pekstudios.pekbooks.core.network.remote.OpenLibraryApi
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

class CatalogRepositoryImplTest {

    private val api = FakeOpenLibraryApi()
    private val repository = CatalogRepositoryImpl(api)

    @Test
    fun `a found book has its author, year and cover`() = runTest {
        api.answer = found(FoundBookDto("/works/OL27482W", "The Hobbit", listOf("J.R.R. Tolkien"), 1937, 14_627_509))

        assertThat(repository.search("  hobbit ")).isEqualTo(
            PekResult.Success(
                CatalogPage(
                    listOf(
                        CatalogBook(
                            CatalogBookId("OL27482W"),
                            "The Hobbit",
                            listOf("J.R.R. Tolkien"),
                            1937,
                            "https://covers.openlibrary.org/b/id/14627509-M.jpg",
                        ),
                    ),
                ),
            ),
        )
        assertThat(api.asked).containsExactly("hobbit" to 1)
    }

    /** Open Library is written by its readers, so anything can be missing. */
    @Test
    fun `a book without a name or a usable id is left out`() = runTest {
        api.answer = found(
            null,
            FoundBookDto(key = null, title = "No id"),
            FoundBookDto("/works/../admin", "Strange id"),
            FoundBookDto("/works/OL1W", title = " "),
            FoundBookDto("/works/OL2W", "Duck", listOf(null, "", "Ann"), cover = -1),
            FoundBookDto("/works/OL3W", "Goose"),
        )

        assertThat(page("duck").books).containsExactly(
            CatalogBook(CatalogBookId("OL2W"), "Duck", listOf("Ann")),
            CatalogBook(CatalogBookId("OL3W"), "Goose"),
        ).inOrder()
    }

    /** Two equal books in a list would crash it. */
    @Test
    fun `the same book comes once`() = runTest {
        api.answer = found(FoundBookDto("/works/OL2W", "Duck"), FoundBookDto("/works/OL2W", "Duck"))

        assertThat(page("duck").books).hasSize(1)
    }

    @Test
    fun `there is more until the last page`() = runTest {
        val books = listOf(FoundBookDto("/works/OL2W", "Duck"), FoundBookDto(key = null, title = null))

        api.answer = FoundBooksDto(count = 5, start = 2, books)
        assertThat(page("duck", page = 2).hasMore).isTrue()

        api.answer = FoundBooksDto(count = 4, start = 2, books)
        assertThat(page("duck", page = 2).hasMore).isFalse()
        assertThat(api.asked.last()).isEqualTo("duck" to 2)

        // Or the app would ask for ever.
        api.answer = FoundBooksDto(count = 4, start = 2, emptyList())
        assertThat(page("duck", page = 2).hasMore).isFalse()
        api.answer = FoundBooksDto(count = null, start = null, books = null)
        assertThat(page("duck")).isEqualTo(CatalogPage())
    }

    /** The server would say that it is wrong. */
    @Test
    fun `a very short text is not sent`() = runTest {
        api.answer = found(FoundBookDto("/works/OL2W", "Duck"))

        assertThat(page(" it ")).isEqualTo(CatalogPage())
        assertThat(api.asked).isEmpty()
    }

    @Test
    fun `without the internet it says so`() = runTest {
        api.error = IOException("offline")

        assertThat(repository.search("duck")).isEqualTo(PekResult.Failure(DataError.Network))
    }

    private suspend fun page(text: String, page: Int = 1) = (repository.search(text, page) as PekResult.Success).data

    private fun found(vararg books: FoundBookDto?) = FoundBooksDto(books.size, start = 0, books.toList())

    private class FakeOpenLibraryApi : OpenLibraryApi {
        var answer = FoundBooksDto(count = 0, start = 0, books = emptyList())
        var error: IOException? = null
        val asked = mutableListOf<Pair<String, Int>>()

        override suspend fun search(text: String, page: Int): FoundBooksDto {
            asked += text to page
            error?.let { throw it }
            return answer
        }
    }
}
