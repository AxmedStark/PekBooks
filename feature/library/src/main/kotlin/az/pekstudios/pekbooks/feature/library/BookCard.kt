package az.pekstudios.pekbooks.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.platform.ui.component.PekCard
import coil.compose.AsyncImage
import java.io.File

private const val PERCENT = 100

@Composable
internal fun BookCard(book: Book, onClick: () -> Unit, onRemoveClick: () -> Unit, modifier: Modifier = Modifier) {
    PekCard(modifier = modifier, onClick = onClick) {
        Cover(book.cover)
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

/** Most covers have about this shape. A book without one gets a sign, so that the titles stay in one line. */
@Composable
private fun Cover(picture: File?) = Box(
    modifier = Modifier
        .size(width = 56.dp, height = 84.dp)
        .clip(MaterialTheme.shapes.small)
        .background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center,
) {
    if (picture != null) {
        AsyncImage(picture, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    } else {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SmallText(text: String) = Text(
    text = text,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    style = MaterialTheme.typography.bodyMedium,
)

/** The copy may be the only one that is left, so it asks first. */
@Composable
internal fun RemoveBookDialog(book: Book, onRemove: () -> Unit, onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = {
        Text(
            text = stringResource(R.string.remove_title, book.title),
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    },
    text = { Text(stringResource(R.string.remove_about)) },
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
