package az.pekstudios.pekbooks.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekbooks.core.model.CatalogBook
import az.pekstudios.pekbooks.core.model.CatalogBookId
import az.pekstudios.pekbooks.core.ui.BookCover
import az.pekstudios.pekbooks.core.ui.SmallText
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekBackButton
import az.pekstudios.platform.ui.component.PekCard
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

/** One next to the other on a tablet. */
private val BOOK_WIDTH = 320.dp

/** What can be done on the search screen. */
internal class SearchActions(
    val onTextChange: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onBackClick: () -> Unit = {},
)

/** Finds books that are not on this phone. */
@Composable
fun SearchScreen(onBackClick: () -> Unit) = SearchScreen(onBackClick, hiltViewModel())

@Composable
private fun SearchScreen(onBackClick: () -> Unit, viewModel: SearchViewModel) {
    val text by viewModel.text.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchContent(
        text = text,
        uiState = uiState,
        actions = SearchActions(
            onTextChange = viewModel::onTextChange,
            onRetry = viewModel::retry,
            onLoadMore = viewModel::loadMore,
            onBackClick = onBackClick,
        ),
    )
}

@Composable
internal fun SearchContent(text: String, uiState: SearchUiState, actions: SearchActions) {
    // Also above the keyboard, or it would lie over the last books.
    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PekBackButton(actions.onBackClick)
            SearchField(text, actions.onTextChange, modifier = Modifier.weight(1f))
        }

        when (uiState) {
            SearchUiState.Idle -> PekEmptyView(stringResource(R.string.search_start))
            SearchUiState.Loading -> PekLoadingView()
            is SearchUiState.Nothing -> PekEmptyView(stringResource(R.string.search_nothing, uiState.text))
            is SearchUiState.Failed -> PekErrorView(uiState.error, onRetry = actions.onRetry)
            is SearchUiState.Found -> FoundBooks(uiState, actions.onLoadMore)
        }
    }
}

@Composable
private fun FoundBooks(found: SearchUiState.Found, onLoadMore: () -> Unit) = LazyVerticalGrid(
    columns = GridCells.Adaptive(BOOK_WIDTH),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    items(found.books, key = { it.id.key }) { FoundBookCard(it) }
    if (found.hasMore) {
        item(key = "more", span = { GridItemSpan(maxLineSpan) }) { NextPage(found, onLoadMore) }
    }
}

/** Asks for more as soon as the user sees it. After an error only when the user wants it. */
@Composable
private fun NextPage(found: SearchUiState.Found, onLoadMore: () -> Unit) {
    if (found.moreError != null) {
        PekErrorView(found.moreError, onRetry = onLoadMore)
    } else {
        LaunchedEffect(found.page) { onLoadMore() }
        PekLoadingView()
    }
}

@Composable
private fun FoundBookCard(book: CatalogBook) = PekCard {
    BookCover(book.cover)
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = book.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        if (book.authors.isNotEmpty()) SmallText(book.authors.joinToString())
        book.year?.let { SmallText(it.toString()) }
    }
}

@Preview
@Composable
internal fun SearchPreview() = PekTheme {
    val books = listOf(
        CatalogBook(CatalogBookId("OL1W"), "The Space Duck", listOf("Ann Frog"), year = 2019),
        CatalogBook(
            CatalogBookId("OL2W"),
            "The Space Duck and the very long way home through all the stars there are",
            listOf("Ann Frog", "Ben Toad", "Christina Salamander", "Dan Newt"),
            year = 2024,
        ),
        CatalogBook(CatalogBookId("OL3W"), "Space ducks of the world"),
    )
    Surface {
        SearchContent(
            "space duck",
            SearchUiState.Found(books, hasMore = true, moreError = DataError.Network),
            SearchActions(),
        )
    }
}

/** With a short text, because an empty field has a cursor that blinks, and its picture would change. */
@Preview
@Composable
internal fun SearchStartPreview() = PekTheme {
    Surface { SearchContent("sp", SearchUiState.Idle, SearchActions()) }
}

@Preview
@Composable
internal fun SearchErrorPreview() = PekTheme {
    Surface { SearchContent("space duck", SearchUiState.Failed(DataError.Server), SearchActions()) }
}
