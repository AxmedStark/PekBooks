package az.pekstudios.pekbooks.core.data.book

import android.net.Uri
import android.provider.DocumentsContract

private val ENDING = Regex("(?<=.)(\\.fb2)?\\.(epub|fb2|txt|pdf|zip)$", RegexOption.IGNORE_CASE)

private val BOOK_ENDINGS = listOf(".epub", ".fb2", ".fb2.zip", ".txt", ".pdf")

internal fun titleOf(fileName: String): String = fileName.replace(ENDING, "")

/** A zip alone can be anything. Who wants to can still open it as a single file. */
internal fun isBook(fileName: String): Boolean = BOOK_ENDINGS.any { fileName.endsWith(it, ignoreCase = true) }

/** Android gives a file one address alone and another one in a chosen folder. This is the same for both. */
internal fun sourceOf(address: Uri): String = try {
    DocumentsContract.buildDocumentUri(address.authority, DocumentsContract.getDocumentId(address)).toString()
} catch (_: IllegalArgumentException) {
    address.toString()
}
