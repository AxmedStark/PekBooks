package az.pekstudios.pekbooks.feature.search

import app.cash.turbine.test
import az.pekstudios.pekbooks.core.model.CatalogBook
import az.pekstudios.pekbooks.core.model.CatalogBookId
import az.pekstudios.pekbooks.core.model.CatalogPage
import az.pekstudios.pekbooks.core.testing.repository.FakeCatalogRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    // Standard, not Unconfined, so the test decides when the user has stopped typing.
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeCatalogRepository()
    private val viewModel by lazy { SearchViewModel(repository) }

    @Test
    fun `a text shorter than three letters is not sent`() = runTest {
        viewModel.uiState.test {
            assertThat(awaitItem()).isEqualTo(SearchUiState.Idle)

            viewModel.onTextChange(" du ")
            advanceTimeBy(2_000)

            assertThat(viewModel.text.value).isEqualTo(" du ")
            assertThat(repository.searches).isEmpty()
            expectNoEvents()
        }
    }

    @Test
    fun `shows what was found`() = runTest {
        repository.pages[1] = found(DUCK)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onTextChange("  duck  ")

            assertThat(awaitItem()).isEqualTo(SearchUiState.Loading)
            assertThat(awaitItem()).isEqualTo(SearchUiState.Found(listOf(DUCK)))
            assertThat(repository.searches).containsExactly("duck" to 1)
        }
    }

    /** Open Library allows one request a second. */
    @Test
    fun `quick typing sends only the last text`() = runTest {
        viewModel.uiState.test {
            awaitItem()

            listOf("duc", "duck", "ducks").forEach {
                viewModel.onTextChange(it)
                advanceTimeBy(300)
            }
            advanceTimeBy(2_000)

            assertThat(repository.searches).containsExactly("ducks" to 1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `says which text found nothing`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            viewModel.onTextChange("zzz ")
            awaitItem() // Loading

            assertThat(awaitItem()).isEqualTo(SearchUiState.Nothing("zzz"))
        }
    }

    @Test
    fun `a failed search can be sent again`() = runTest {
        repository.pages[1] = PekResult.Failure(DataError.Server)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onTextChange("duck")
            awaitItem() // Loading
            assertThat(awaitItem()).isEqualTo(SearchUiState.Failed(DataError.Server))

            repository.pages[1] = found(DUCK)
            viewModel.retry()

            assertThat(awaitItem()).isEqualTo(SearchUiState.Loading)
            assertThat(awaitItem()).isEqualTo(SearchUiState.Found(listOf(DUCK)))
        }
    }

    /** The order of the answers can change between two pages, so a book can come again. */
    @Test
    fun `the next page is added, and no book is there twice`() = runTest {
        repository.pages[1] = found(DUCK, FROG, hasMore = true)
        repository.pages[2] = found(FROG, TOAD)
        viewModel.searchDuck()

        viewModel.loadMore()
        advanceTimeBy(2_000)

        assertThat(viewModel.uiState.value).isEqualTo(SearchUiState.Found(listOf(DUCK, FROG, TOAD), page = 2))
        assertThat(repository.searches).containsExactly("duck" to 1, "duck" to 2).inOrder()
    }

    @Test
    fun `after the last page nothing more is asked`() = runTest {
        repository.pages[1] = found(DUCK)
        viewModel.searchDuck()

        viewModel.loadMore()
        advanceTimeBy(2_000)

        assertThat(repository.searches).containsExactly("duck" to 1)
    }

    @Test
    fun `a next page that fails leaves the books, and can be tried again`() = runTest {
        repository.pages[1] = found(DUCK, hasMore = true)
        repository.pages[2] = PekResult.Failure(DataError.Network)
        viewModel.searchDuck()

        viewModel.loadMore()
        advanceTimeBy(2_000)
        assertThat(viewModel.uiState.value)
            .isEqualTo(SearchUiState.Found(listOf(DUCK), hasMore = true, moreError = DataError.Network))

        repository.pages[2] = found(FROG)
        viewModel.loadMore()
        advanceTimeBy(2_000)

        assertThat(viewModel.uiState.value).isEqualTo(SearchUiState.Found(listOf(DUCK, FROG), page = 2))
    }

    /** The list shows its end again after a tap on "Retry". It must not ask for ever while the service is down. */
    @Test
    fun `a wish while the next page is on its way does not count`() = runTest {
        repository.pages[1] = found(DUCK, hasMore = true)
        repository.pages[2] = PekResult.Failure(DataError.Network)
        viewModel.searchDuck()

        repository.answerMs = 1_000
        viewModel.loadMore()
        advanceTimeBy(500)
        viewModel.loadMore()
        advanceTimeBy(10_000)

        assertThat(repository.searches).containsExactly("duck" to 1, "duck" to 2).inOrder()
    }

    /** The end of the old list was reached just before the text changed. */
    @Test
    fun `a wish for more belongs to its own search`() = runTest {
        repository.pages[1] = found(DUCK)
        viewModel.searchDuck()
        viewModel.loadMore()

        repository.pages[1] = found(FROG, hasMore = true)
        viewModel.onTextChange("frog")
        advanceTimeBy(2_000)

        assertThat(repository.searches).containsExactly("duck" to 1, "frog" to 1).inOrder()
    }

    /** A page can have only entries without a title. */
    @Test
    fun `an empty page is not the end when there are more`() = runTest {
        repository.pages[1] = found(hasMore = true)
        viewModel.searchDuck()

        assertThat(viewModel.uiState.value).isEqualTo(SearchUiState.Found(emptyList(), hasMore = true))
    }

    /** The user looks at something else for a while. Asking again would be slow, and lose the place in the list. */
    @Test
    fun `coming back to the screen does not search again`() = runTest {
        repository.pages[1] = found(DUCK)
        viewModel.searchDuck()
        advanceTimeBy(60_000)

        viewModel.uiState.test {
            assertThat(awaitItem()).isEqualTo(SearchUiState.Found(listOf(DUCK)))
            advanceTimeBy(2_000)
            expectNoEvents()
        }
        assertThat(repository.searches).hasSize(1)
    }

    /** The screen looks for a moment, and goes again. */
    private suspend fun SearchViewModel.searchDuck() = uiState.test {
        awaitItem()
        onTextChange("duck")
        awaitItem() // Loading
        awaitItem()
    }

    private companion object {
        val DUCK = CatalogBook(CatalogBookId("OL1W"), "The Space Duck")
        val FROG = CatalogBook(CatalogBookId("OL2W"), "The Time Frog")
        val TOAD = CatalogBook(CatalogBookId("OL3W"), "The Toad")

        fun found(vararg books: CatalogBook, hasMore: Boolean = false) =
            PekResult.Success(CatalogPage(books.toList(), hasMore))
    }
}
