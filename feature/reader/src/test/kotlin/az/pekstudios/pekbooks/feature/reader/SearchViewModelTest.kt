package az.pekstudios.pekbooks.feature.reader

import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.LocatorCollection
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.search.SearchIterator
import org.readium.r2.shared.publication.services.search.SearchService
import org.readium.r2.shared.publication.services.search.SearchTry
import org.readium.r2.shared.publication.services.search.searchServiceFactory
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalReadiumApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModel = SearchViewModel()

    @Test
    fun `the places of all chapters are found`() {
        viewModel.search(bookWith(2, 0, 3), " duck ")

        val state = result()
        assertThat(state.text).isEqualTo("duck")
        assertThat(state.found).hasSize(5)
    }

    @Test
    fun `a new search forgets the old places`() {
        viewModel.search(bookWith(2), "duck")
        result()

        viewModel.search(bookWith(0), "cat")

        assertThat(result()).isEqualTo(SearchUiState("cat"))
    }

    @Test
    fun `the list ends at a number that people can look through`() {
        viewModel.search(bookWith(MAX_FOUND - 1, 400, 400), "a")

        assertThat(result().found).hasSize(MAX_FOUND)
    }

    @Test
    fun `no text is no search`() {
        viewModel.search(bookWith(2), "duck")
        result()

        viewModel.search(bookWith(2), "  ")

        assertThat(viewModel.uiState.value).isEqualTo(SearchUiState())
    }

    private fun result(): SearchUiState = runBlocking {
        withTimeout(5.seconds) { viewModel.uiState.first { !it.isSearching && it.text.isNotEmpty() } }
    }

    /** Has so many places in each of its chapters, whatever is searched for. */
    private fun bookWith(vararg places: Int): Publication {
        val chapters = places.indices.map { Link(checkNotNull(Url("$it.xhtml")), MediaType.XHTML) }
        val place = Locator(checkNotNull(Url("0.xhtml")), MediaType.XHTML)
        return Publication(
            Manifest(metadata = Metadata(), readingOrder = chapters),
            servicesBuilder = Publication.ServicesBuilder().apply {
                searchServiceFactory = {
                    object : SearchService {
                        override val options = SearchService.Options()

                        override suspend fun search(query: String, options: SearchService.Options?) =
                            object : SearchIterator {
                                private val left = places.toMutableList()

                                override suspend fun next(): SearchTry<LocatorCollection?> = Try.success(
                                    left.removeFirstOrNull()?.let { LocatorCollection(locators = List(it) { place }) },
                                )
                            }
                    }
                }
            },
        )
    }
}
