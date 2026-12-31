package az.pekstudios.pekbooks.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.LocalizedString
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType

@Composable
fun ReaderScreen(bookId: BookId, onBackClick: () -> Unit, viewModel: ReaderViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pages = remember { BookPagesState() }

    LaunchedEffect(bookId) {
        viewModel.open(bookId)
    }

    ReaderContent(uiState, onBackClick, onRetry = viewModel::retry, onChapterClick = pages::open) {
            book,
            onTap,
            onLinkClick,
        ->
        BookPages(book, uiState.place, pages, viewModel::onPlaceChange, onTap, onLinkClick)
    }
}

/** [pages] shows the text of the book. */
@Composable
internal fun ReaderContent(
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onChapterClick: (Link) -> Unit,
    pages: @Composable (book: Publication, onTap: () -> Unit, onLinkClick: (AbsoluteUrl) -> Unit) -> Unit,
) {
    val book = uiState.book
    // The pages are white. So is the space around them, or the edges would flicker in the dark theme.
    val background = if (book != null) Color.White else MaterialTheme.colorScheme.background
    Box(modifier = Modifier.fillMaxSize().background(background)) {
        when {
            book != null -> OpenBook(book, uiState.place, onBackClick, onChapterClick, pages)

            uiState.error != null -> {
                PekErrorView(uiState.error, modifier = Modifier.align(Alignment.Center), onRetry = onRetry)
                TitleBar(title = "", onBackClick = onBackClick)
            }

            else -> {
                PekLoadingView(modifier = Modifier.align(Alignment.Center))
                TitleBar(title = "", onBackClick = onBackClick)
            }
        }
    }
}

@Composable
private fun BoxScope.OpenBook(
    book: Publication,
    place: Locator?,
    onBackClick: () -> Unit,
    onChapterClick: (Link) -> Unit,
    pages: @Composable (book: Publication, onTap: () -> Unit, onLinkClick: (AbsoluteUrl) -> Unit) -> Unit,
) {
    val chapters = remember(book) { book.chapters() }
    var areBarsShown by rememberSaveable { mutableStateOf(true) }
    var areContentsShown by rememberSaveable { mutableStateOf(false) }
    var link by rememberSaveable { mutableStateOf<String?>(null) }

    pages(book, { areBarsShown = !areBarsShown }, { link = it.toString() })

    if (areBarsShown) {
        TitleBar(book.metadata.title.orEmpty(), onBackClick) {
            if (chapters.isNotEmpty()) ContentsButton(onClick = { areContentsShown = true })
        }
        place?.locations?.totalProgression?.let { ProgressBar(it, modifier = Modifier.align(Alignment.BottomCenter)) }
    } else {
        HideSystemBars()
    }

    if (areContentsShown) {
        BackHandler { areContentsShown = false }
        ContentsList(
            chapters = chapters,
            onCloseClick = { areContentsShown = false },
            onChapterClick = {
                areContentsShown = false
                areBarsShown = false
                onChapterClick(it.link)
            },
        )
    }
    link?.let { LinkQuestion(address = it, onDismiss = { link = null }) }
}

internal val PREVIEW_BOOK = Publication(
    Manifest(
        metadata = Metadata(localizedTitle = LocalizedString("The Space Duck")),
        tableOfContents = listOf(
            previewLink("Part one", previewLink("The egg"), previewLink("The first flight")),
            previewLink("Part two", previewLink("Home")),
        ),
    ),
)

private fun previewLink(title: String, vararg children: Link) =
    Link(checkNotNull(Url("$title.xhtml".replace(' ', '-'))), title = title, children = children.toList())

@Preview
@Composable
internal fun ReaderPreview() = PekTheme {
    val place = Locator(
        checkNotNull(Url("c1.xhtml")),
        MediaType.XHTML,
        locations = Locator.Locations(totalProgression = 0.374),
    )
    ReaderContent(ReaderUiState(PREVIEW_BOOK, place), {}, {}, {}) { _, _, _ -> }
}

@Preview
@Composable
internal fun ReaderErrorPreview() = PekTheme {
    ReaderContent(ReaderUiState(error = DataError.File.Damaged), {}, {}, {}) { _, _, _ -> }
}
