package az.pekstudios.pekbooks.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView

/** The opened books, then the other ones of the folder. */
@Composable
internal fun BookList(
    books: List<Book>,
    folder: FolderUiState,
    actions: HomeActions,
    onRemoveClick: (BookId) -> Unit,
    onRemoveFolderClick: () -> Unit,
) = LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    items(books, key = { it.id.key }) { book ->
        BookCard(
            book = book,
            onClick = { actions.onBookClick(book.id) },
            onRemoveClick = { onRemoveClick(book.id) },
        )
    }
    if (folder.isChosen) item { FolderHeading(onRemoveFolderClick) }
    if (folder.isLoading) item { PekLoadingView() }
    folder.error?.let { error -> item { PekErrorView(error, onRetry = actions.folder.onRetry) } }
    folderBooks(folder, actions.onFileChosen)
}

private fun LazyListScope.folderBooks(folder: FolderUiState, onClick: (String) -> Unit) {
    val books = folder.books ?: return
    if (books.isEmpty()) item { PekEmptyView(stringResource(R.string.no_folder_books)) }
    items(books, key = { it.address }) { book -> FolderBookCard(book, onClick = { onClick(book.address) }) }
}

/** The books below can't be removed one by one, because they are the user's own files. */
@Composable
private fun FolderHeading(onRemoveClick: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
        text = stringResource(R.string.in_your_folder),
        modifier = Modifier.weight(1f).semantics { heading() },
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.titleMedium,
    )
    IconButton(onClick = onRemoveClick) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.remove_folder),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
