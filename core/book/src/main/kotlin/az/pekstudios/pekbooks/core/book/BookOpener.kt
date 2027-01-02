package az.pekstudios.pekbooks.core.book

import android.content.Context
import android.os.ParcelFileDescriptor
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import az.pekstudios.platform.files.readFully
import az.pekstudios.platform.files.readingFile
import az.pekstudios.platform.pdf.PdfFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

private val START_OF_PDF = "%PDF-".toByteArray()

/** Opens a book of any kind. The name does not tell what a file is, so this looks into it. */
class BookOpener @Inject constructor(
    @ApplicationContext private val context: Context,
    private val textOpener: BookFileOpener,
) {

    /**
     * [file] belongs to the app. Close the book when nobody reads it any more. [alphabet] is only
     * for text files, and null guesses it.
     */
    suspend fun open(file: File, alphabet: TextAlphabet? = null): PekResult<BookFile> = withContext(Dispatchers.IO) {
        readingFile { file.isPdf() }.flatMap { isPdf ->
            if (isPdf) openPdf(file) else textOpener.open(file, alphabet)
        }
    }

    private fun openPdf(file: File): PekResult<BookFile> =
        readingFile { ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) }
            .flatMap { PdfFile.open(context, it) }
            .map(BookFile::Pdf)

    private fun File.isPdf(): Boolean = inputStream().channel.use { channel ->
        channel.size() >= START_OF_PDF.size &&
            channel.readFully(0, START_OF_PDF.size).array().contentEquals(START_OF_PDF)
    }
}
