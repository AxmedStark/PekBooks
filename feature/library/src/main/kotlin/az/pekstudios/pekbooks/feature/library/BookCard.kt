package az.pekstudios.pekbooks.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.pekbooks.core.ui.BookCover
import az.pekstudios.pekbooks.core.ui.SmallText
import az.pekstudios.platform.ui.component.PekCard

private const val PERCENT = 100

@Composable
internal fun BookCard(book: Book, onClick: () -> Unit, onRemoveClick: () -> Unit, modifier: Modifier = Modifier) {
    PekCard(modifier = modifier, onClick = onClick) {
        BookCover(book.cover)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = book.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            book.author?.let { SmallText(it) }
            book.progress?.let { SmallText(stringResource(R.string.read, (it * PERCENT).toInt())) }
        }
        IconButton(onClick = onRemoveClick) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.remove_book, book.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Its cover and author are known only after it is opened. */
@Composable
internal fun FolderBookCard(book: FolderBook, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PekCard(modifier = modifier, onClick = onClick) {
        BookCover(picture = null)
        Text(
            text = book.title,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
