package az.pekstudios.pekbooks.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.model.Bookmark
import az.pekstudios.platform.ui.theme.PekTheme

/** Deeper parts are not moved further to the right, or there would be no space for their names. */
private const val MAX_DEPTH = 4

/** Covers the book. Shows the chapters, the bookmarks, or both with tabs. */
@Composable
internal fun ContentsList(
    chapters: List<Chapter>,
    bookmarks: List<Bookmark>,
    onCloseClick: () -> Unit,
    onChapterClick: (Chapter) -> Unit,
    onBookmarkClick: (Bookmark) -> Unit,
    onBookmarkRemove: (Bookmark) -> Unit,
    areBookmarksFirst: Boolean = false,
) {
    var areBookmarksChosen by rememberSaveable { mutableStateOf(areBookmarksFirst) }
    val areBookmarksShown = bookmarks.isNotEmpty() && (areBookmarksChosen || chapters.isEmpty())
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            if (chapters.isEmpty() || bookmarks.isEmpty()) {
                val title = if (chapters.isEmpty()) R.string.bookmarks else R.string.contents
                TitleBar(stringResource(title), onBackClick = onCloseClick)
            } else {
                TitleBar(title = "", onBackClick = onCloseClick)
                Tabs(areBookmarksShown, onChoose = { areBookmarksChosen = it })
            }
            if (areBookmarksShown) {
                BookmarksList(bookmarks, onBookmarkClick, onBookmarkRemove)
            } else {
                Chapters(chapters, onChapterClick)
            }
        }
    }
}

@Composable
private fun Tabs(areBookmarksShown: Boolean, onChoose: (areBookmarks: Boolean) -> Unit) {
    SecondaryTabRow(
        selectedTabIndex = if (areBookmarksShown) 1 else 0,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Tab(
            selected = !areBookmarksShown,
            onClick = { onChoose(false) },
            text = { Text(stringResource(R.string.contents)) },
        )
        Tab(
            selected = areBookmarksShown,
            onClick = { onChoose(true) },
            text = { Text(stringResource(R.string.bookmarks)) },
        )
    }
}

@Composable
private fun Chapters(chapters: List<Chapter>, onClick: (Chapter) -> Unit) {
    LazyColumn {
        items(chapters) { chapter ->
            Text(
                text = chapter.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick(chapter) }
                    .padding(start = 16.dp + 16.dp * chapter.depth.coerceAtMost(MAX_DEPTH), end = 16.dp)
                    .padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Preview
@Composable
internal fun ContentsListPreview() = PekTheme {
    ContentsList(PREVIEW_BOOK.publication.chapters(), bookmarks = emptyList(), {}, {}, {}, {})
}
