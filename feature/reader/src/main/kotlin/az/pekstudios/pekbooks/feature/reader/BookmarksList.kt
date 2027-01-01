package az.pekstudios.pekbooks.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.model.Bookmark
import az.pekstudios.platform.ui.theme.PekTheme

private const val PERCENT = 100

/** Marks the page that is open. */
@Composable
internal fun BookmarkButton(isMarked: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (isMarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
            contentDescription = stringResource(if (isMarked) R.string.remove_bookmark else R.string.add_bookmark),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** For a book that has no contents list, where the bookmarks are otherwise. */
@Composable
internal fun BookmarksButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.Filled.Bookmarks,
            contentDescription = stringResource(R.string.bookmarks),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun BookmarksList(bookmarks: List<Bookmark>, onClick: (Bookmark) -> Unit, onRemove: (Bookmark) -> Unit) {
    LazyColumn {
        items(bookmarks, key = { it.position }) { BookmarkRow(it, onClick, onRemove) }
    }
}

@Composable
private fun BookmarkRow(bookmark: Bookmark, onClick: (Bookmark) -> Unit, onRemove: (Bookmark) -> Unit) {
    val percent = (bookmark.progress * PERCENT).toInt()
    val title = bookmark.title ?: bookmark.toPage()?.let { stringResource(R.string.page, it + 1) }
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick(bookmark) }.padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            title?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                text = stringResource(R.string.percent, percent),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        IconButton(onClick = { onRemove(bookmark) }) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.remove_bookmark_at, percent),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal val PREVIEW_BOOKMARKS = listOf(
    Bookmark("1", title = "The egg", progress = 0.12),
    Bookmark("2", title = "The first flight", progress = 0.374),
    Bookmark("3", title = "Home", progress = 0.8),
)

@Preview
@Composable
internal fun BookmarksListPreview() = PekTheme {
    ContentsList(
        chapters = PREVIEW_BOOK.publication.chapters(),
        bookmarks = PREVIEW_BOOKMARKS,
        onCloseClick = {},
        onChapterClick = {},
        onBookmarkClick = {},
        onBookmarkRemove = {},
        areBookmarksFirst = true,
    )
}
