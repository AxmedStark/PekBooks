package az.pekstudios.pekbooks.feature.reader

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.HideSystemBars
import az.pekstudios.platform.ui.zoom.ZoomState
import az.pekstudios.platform.ui.zoom.zoomGestures
import az.pekstudios.platform.ui.zoom.zoomedBy
import kotlinx.coroutines.launch

/** A page is drawn this much wider than the screen, to stay sharp when it is zoomed in. */
private const val ZOOM_DETAIL = 2

/** An open PDF with its bars. [draw] makes the picture of a page, as wide as it is asked to. */
@Composable
internal fun BoxScope.OpenPdf(
    title: String,
    pageCount: Int,
    startPage: Int,
    draw: suspend (index: Int, width: Int) -> PekResult<Bitmap>,
    onBackClick: () -> Unit,
    onPageShown: (Int) -> Unit,
    bookmarks: PageBookmarks = PageBookmarks(),
) {
    val pagerState = rememberPagerState(initialPage = startPage) { pageCount }
    var areBarsShown by rememberSaveable { mutableStateOf(false) }
    var areBookmarksShown by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentOnPageShown by rememberUpdatedState(onPageShown)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { currentOnPageShown(it) }
    }

    PdfPages(pagerState, draw, onTap = { areBarsShown = !areBarsShown })

    if (areBarsShown) {
        TitleBar(title, onBackClick) {
            bookmarks.onToggle?.let { BookmarkButton(bookmarks.isPageMarked, onClick = it) }
            if (bookmarks.all.isNotEmpty()) BookmarksButton(onClick = { areBookmarksShown = true })
        }
        PageNumber(pagerState.currentPage + 1, pageCount, Modifier.align(Alignment.BottomCenter))
    } else {
        HideSystemBars()
    }

    if (areBookmarksShown) {
        BackHandler { areBookmarksShown = false }
        ContentsList(
            chapters = emptyList(),
            bookmarks = bookmarks.all,
            onCloseClick = { areBookmarksShown = false },
            onChapterClick = {},
            onBookmarkClick = { bookmark ->
                areBookmarksShown = false
                areBarsShown = false
                bookmark.toPage()?.let { scope.launch { pagerState.scrollToPage(it) } }
            },
            onBookmarkRemove = {
                // Nothing else would be left in the list.
                if (bookmarks.all.size == 1) areBookmarksShown = false
                bookmarks.onRemove(it)
            },
        )
    }
}

/** One page after the other, to swipe. */
@Composable
private fun PdfPages(
    pagerState: PagerState,
    draw: suspend (index: Int, width: Int) -> PekResult<Bitmap>,
    onTap: () -> Unit,
) {
    // The next page is on the right, also on a phone in Arabic.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // The next page is drawn while the user still reads this one.
            beyondViewportPageCount = 1,
        ) { index ->
            PdfPage(index, isShown = index == pagerState.settledPage, draw, onTap)
        }
    }
}

/** One page, as large as the screen allows. Two fingers or a double tap zoom in. */
@Composable
private fun PdfPage(
    index: Int,
    isShown: Boolean,
    draw: suspend (index: Int, width: Int) -> PekResult<Bitmap>,
    onTap: () -> Unit,
) {
    val zoom = remember { ZoomState() }
    val width = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    var attempt by remember { mutableIntStateOf(0) }
    val picture by produceState<PekResult<Bitmap>?>(null, draw, width, attempt) {
        value = null
        value = draw(index, width * ZOOM_DETAIL)
    }

    LaunchedEffect(isShown) {
        if (!isShown) zoom.reset()
    }

    Box(
        modifier = Modifier.fillMaxSize().clipToBounds().showOrHideBars(onTap).zoomGestures(zoom, onTap),
        contentAlignment = Alignment.Center,
    ) {
        when (val result = picture) {
            null -> PekLoadingView()
            is PekResult.Failure -> PekErrorView(result.error, onRetry = { attempt++ })
            is PekResult.Success -> PagePicture(result.data, index, zoom)
        }
    }
}

@Composable
private fun PagePicture(picture: Bitmap, index: Int, zoom: ZoomState) {
    LaunchedEffect(picture) {
        zoom.page = Size(picture.width.toFloat(), picture.height.toFloat())
    }
    Image(
        bitmap = remember(picture) { picture.asImageBitmap() },
        contentDescription = stringResource(R.string.page, index + 1),
        modifier = Modifier.fillMaxSize().zoomedBy(zoom),
    )
}

/** For a screen reader, which does not tap. */
@Composable
private fun Modifier.showOrHideBars(onClick: () -> Unit): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    val label = stringResource(R.string.show_or_hide_bars)
    return semantics {
        onClick(label) {
            currentOnClick()
            true
        }
    }
}
