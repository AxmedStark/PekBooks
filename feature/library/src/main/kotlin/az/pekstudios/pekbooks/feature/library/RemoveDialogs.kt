package az.pekstudios.pekbooks.feature.library

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import az.pekstudios.pekbooks.core.model.Book

/** The copy may be the only one that is left, so it asks first. */
@Composable
internal fun RemoveBookDialog(book: Book, onRemove: () -> Unit, onClose: () -> Unit) = RemoveDialog(
    title = stringResource(R.string.remove_title, book.title),
    text = stringResource(R.string.remove_about),
    onRemove = onRemove,
    onClose = onClose,
)

@Composable
internal fun RemoveFolderDialog(onRemove: () -> Unit, onClose: () -> Unit) = RemoveDialog(
    title = stringResource(R.string.remove_folder_title),
    text = stringResource(R.string.remove_folder_about),
    onRemove = onRemove,
    onClose = onClose,
)

@Composable
private fun RemoveDialog(title: String, text: String, onRemove: () -> Unit, onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title, maxLines = 4, overflow = TextOverflow.Ellipsis) },
    text = { Text(text) },
    confirmButton = {
        TextButton(
            onClick = {
                onRemove()
                onClose()
            },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Text(stringResource(R.string.remove))
        }
    },
    dismissButton = {
        TextButton(onClick = onClose) {
            Text(stringResource(R.string.cancel))
        }
    },
)
