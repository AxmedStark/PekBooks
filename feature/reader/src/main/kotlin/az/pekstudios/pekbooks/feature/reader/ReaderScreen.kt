package az.pekstudios.pekbooks.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekbooks.core.book.BookFile
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.HideSystemBars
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
fun ReaderScreen(
    bookId: BookId,
    onBackClick: () -> Unit,
    viewModel: ReaderViewModel = hiltViewModel(),
    bookmarksViewModel: BookmarksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bookmarks by bookmarksViewModel.bookmarks.collectAsStateWithLifecycle()
    val placesBeforeLinks = rememberSaveable(saver = PlacesBeforeLinks.Saver) { PlacesBeforeLinks() }
    val scope = rememberCoroutineScope()
    val pages = remember { BookPagesState(placesBeforeLinks, scope) }

    LaunchedEffect(bookId) {
        viewModel.open(bookId)
        bookmarksViewModel.open(bookId)
    }
    val page = remember(uiState.book, uiState.place, uiState.page) { uiState.currentBookmark() }

    // Before the content, whose panel and contents list have to close first.
    BackToText(placesBeforeLinks, onReturn = pages::open)
    ReaderContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetry = viewModel::retry,
        onChapterClick = pages::open,
        onLookChange = viewModel::onLookChange,
        onPageShown = viewModel::onPageShown,
        bookmarks = PageBookmarks(
            all = bookmarks,
            isPageMarked = remember(page, bookmarks) { page != null && bookmarks.any(page::isSamePageAs) },
            onToggle = page?.let { { bookmarksViewModel.toggle(it) } },
            onRemove = bookmarksViewModel::remove,
        ),
        onBookmarkClick = pages::openBookmark,
    ) { book, onTap, onLinkClick ->
        val preferences = uiState.look.toPreferences(isSystemInDarkTheme())
        BookPages(book, uiState.place, preferences, pages, viewModel::onPlaceChange, onTap, onLinkClick)
    }
}

/** [pages] shows the text of a book that has no fixed pages. */
@Composable
internal fun ReaderContent(
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onChapterClick: (Link) -> Unit,
    onLookChange: (ReadingLook) -> Unit,
    onPageShown: (Int) -> Unit,
    bookmarks: PageBookmarks = PageBookmarks(),
    onBookmarkClick: (Locator) -> Unit = {},
    pages: @Composable (book: Publication, onTap: () -> Unit, onLinkClick: (AbsoluteUrl) -> Unit) -> Unit,
) {
    val book = uiState.book
    // The space around the text has its color, or the edges would stand out.
    val pageBackground = uiState.look.colorsOn(isSystemInDarkTheme()).background
    val background = if (book is BookFile.Text) pageBackground else MaterialTheme.colorScheme.background
    Box(modifier = Modifier.fillMaxSize().background(background)) {
        when {
            book is BookFile.Text ->
                OpenText(
                    book.publication,
                    uiState,
                    onBackClick,
                    onChapterClick,
                    onLookChange,
                    bookmarks,
                    onBookmarkClick,
                    pages,
                )

            book is BookFile.Pdf -> {
                val drawer = remember(book) { PdfDrawer(book.pages) }
                OpenPdf(
                    uiState.title,
                    book.pages.pageCount,
                    uiState.page,
                    drawer::draw,
                    onBackClick,
                    onPageShown,
                    bookmarks,
                )
            }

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

/** Part of the height of the screen. */
private const val LARGEST_PANEL = 0.6f

@Composable
private fun BoxScope.OpenText(
    book: Publication,
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    onChapterClick: (Link) -> Unit,
    onLookChange: (ReadingLook) -> Unit,
    bookmarks: PageBookmarks,
    onBookmarkClick: (Locator) -> Unit,
    pages: @Composable (book: Publication, onTap: () -> Unit, onLinkClick: (AbsoluteUrl) -> Unit) -> Unit,
) {
    val chapters = remember(book) { book.chapters() }
    // They lie over the page, so at the start they would cover its first lines.
    var areBarsShown by rememberSaveable { mutableStateOf(false) }
    var isLookShown by rememberSaveable { mutableStateOf(false) }
    var areContentsShown by rememberSaveable { mutableStateOf(false) }
    var link by rememberSaveable { mutableStateOf<String?>(null) }

    // With the panel open a tap only closes it.
    val onTap = { if (isLookShown) isLookShown = false else areBarsShown = !areBarsShown }
    pages(book, onTap, { link = it.toString() })

    if (areBarsShown) {
        TitleBar(book.metadata.title ?: uiState.title, onBackClick) {
            LookButton(onClick = { isLookShown = !isLookShown })
            bookmarks.onToggle?.let { BookmarkButton(bookmarks.isPageMarked, onClick = it) }
            when {
                chapters.isNotEmpty() -> ContentsButton(onClick = { areContentsShown = true })
                bookmarks.all.isNotEmpty() -> BookmarksButton(onClick = { areContentsShown = true })
            }
        }
        val bottom = Modifier.align(Alignment.BottomCenter)
        if (isLookShown) {
            BackHandler { isLookShown = false }
            // On a small or turned phone it would cover the page, with no place left for the tap that closes it.
            val lowerPart = bottom.fillMaxHeight(LARGEST_PANEL).wrapContentHeight(Alignment.Bottom)
            LookPanel(uiState.look, uiState.look.colorsOn(isSystemInDarkTheme()), onLookChange, lowerPart)
        } else {
            uiState.place?.locations?.totalProgression?.let { ProgressBar(it, bottom) }
        }
    } else {
        HideSystemBars()
    }

    if (areContentsShown) {
        val showPage = {
            areContentsShown = false
            areBarsShown = false
            isLookShown = false
        }
        BackHandler { areContentsShown = false }
        ContentsList(
            chapters = chapters,
            bookmarks = bookmarks.all,
            onCloseClick = { areContentsShown = false },
            onChapterClick = {
                showPage()
                onChapterClick(it.link)
            },
            onBookmarkClick = {
                showPage()
                it.toLocator()?.let(onBookmarkClick)
            },
            onBookmarkRemove = {
                // Nothing else would be left in the list.
                if (chapters.isEmpty() && bookmarks.all.size == 1) areContentsShown = false
                bookmarks.onRemove(it)
            },
        )
    }
    link?.let { LinkQuestion(address = it, onDismiss = { link = null }) }
}

internal val PREVIEW_BOOK = BookFile.Text(
    Publication(
        Manifest(
            metadata = Metadata(localizedTitle = LocalizedString("The Space Duck")),
            tableOfContents = listOf(
                previewLink("Part one", previewLink("The egg"), previewLink("The first flight")),
                previewLink("Part two", previewLink("Home")),
            ),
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
    val bookmarks = PageBookmarks(PREVIEW_BOOKMARKS, isPageMarked = true, onToggle = {})
    ReaderContent(ReaderUiState(PREVIEW_BOOK, place = place), {}, {}, {}, {}, {}, bookmarks) { _, onTap, _ ->
        // Shows the bars.
        LaunchedEffect(Unit) { onTap() }
    }
}

@Preview
@Composable
internal fun ReaderErrorPreview() = PekTheme {
    ReaderContent(ReaderUiState(error = DataError.File.Damaged), {}, {}, {}, {}, {}) { _, _, _ -> }
}
