package az.pekstudios.pekbooks.feature.reader

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.net.toUri

private const val MAX_LINES = 6

/** A book is never on the internet by itself. Only the user can go there, and sees the address first. */
@Composable
internal fun LinkQuestion(address: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.open_link)) },
        text = { Text(address, overflow = TextOverflow.Ellipsis, maxLines = MAX_LINES) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    context.openInBrowser(address)
                },
            ) { Text(stringResource(R.string.open)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun Context.openInBrowser(address: String) {
    val uri = address.toUri()
    // Any other kind of link could start an app on the phone.
    if (uri.scheme?.lowercase() !in setOf("https", "http")) return
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (_: ActivityNotFoundException) {
        // A phone without a browser. There is nothing to open it with.
    }
}
