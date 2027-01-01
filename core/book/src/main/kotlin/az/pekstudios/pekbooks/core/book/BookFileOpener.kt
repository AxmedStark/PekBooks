@file:OptIn(InternalReadiumApi::class)

package az.pekstudios.pekbooks.core.book

import android.os.ParcelFileDescriptor
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.files.FileProblem
import az.pekstudios.platform.files.SafeZip
import az.pekstudios.platform.files.readFully
import az.pekstudios.platform.files.readingFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.readium.r2.shared.InternalReadiumApi
import org.readium.r2.shared.util.Error
import org.readium.r2.shared.util.FileExtension
import org.readium.r2.shared.util.ThrowableError
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.asset.ContainerAsset
import org.readium.r2.shared.util.data.ReadError
import org.readium.r2.shared.util.format.Format
import org.readium.r2.shared.util.format.FormatSpecification
import org.readium.r2.shared.util.format.Specification
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.mediatype.MediaType
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.epub.EpubParser
import java.io.File
import java.io.FileNotFoundException
import java.nio.channels.FileChannel
import javax.inject.Inject

/** Opens books that are made of text: EPUB, FB2 and TXT. */
class BookFileOpener internal constructor(private val limits: BookLimits) {

    @Inject
    constructor() : this(BookLimits())

    /** [file] belongs to the app. Close the book when nobody reads it any more. */
    suspend fun open(file: File, alphabet: TextAlphabet? = null): PekResult<BookFile.Text> = try {
        val opened = withContext(Dispatchers.IO) {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }
        open(opened, alphabet)
    } catch (_: FileNotFoundException) {
        PekResult.Failure(DataError.File.Unavailable)
    }

    /**
     * Takes over [file]: it is closed together with the book, or right away when opening fails.
     * Close the book when nobody reads it any more.
     */
    suspend fun open(file: ParcelFileDescriptor, alphabet: TextAlphabet? = null): PekResult<BookFile.Text> =
        withContext(Dispatchers.IO) {
            val channel = ParcelFileDescriptor.AutoCloseInputStream(file).channel
            var isOpen = false
            try {
                readingFile { openBook(channel, alphabet) }.also { isOpen = it is PekResult.Success }
            } catch (_: StackOverflowError) {
                // Thousands of parts inside each other. No real book has that, but it would crash the app.
                PekResult.Failure(DataError.File.Damaged)
            } finally {
                // Also when the reader is left while the book still opens.
                if (!isOpen) channel.close()
            }
        }

    private suspend fun openBook(channel: FileChannel, alphabet: TextAlphabet?): BookFile.Text {
        val zip = if (channel.startsWith(START_OF_ZIP)) SafeZip.open(channel) else null
        val fb2 = channel.readFb2(zip)?.let { readFb2(it) }
        val plainText = if (fb2 == null && zip == null) channel.readText(alphabet) else null
        val text = fb2 ?: plainText
        val files = if (text != null) {
            // The whole book is in memory now.
            channel.close()
            text.toFiles()
        } else {
            BookFiles(checkNotNull(zip), limits).also { it.checkEpub() }
        }

        val book = PublicationOpener(EpubParser(NoInternet)).open(
            asset = ContainerAsset(EPUB, files),
            allowUserInteraction = false,
            // Has to be given here. PublicationOpener takes one too, and forgets it when it opens a book.
            onCreatePublication = { container = container.cleaned(manifest, limits) },
        ).getOrElse { throw FileProblem(it.toFileError()) }
        return BookFile.Text(book, isPlainText = plainText != null)
    }

    /** Null when it is no FB2. Many of them come alone in a zip. */
    private fun FileChannel.readFb2(zip: SafeZip?): ByteArray? {
        if (zip != null) {
            val book = zip.items.singleOrNull { it.name.endsWith(".fb2", ignoreCase = true) }
                .takeIf { zip.items.none { it.name == CONTAINER } }
            return book?.let { zip.read(it, limits.fileBytes) }
        }
        val start = start()
        // In UTF-16 every second byte is a zero.
        val isFb2 = "FictionBook" in String(start, Charsets.ISO_8859_1).replace("\u0000", "")
        if (isFb2 && size() > limits.fileBytes) throw FileProblem(DataError.File.TooLarge)
        return if (isFb2) readFully(0, size().toInt()).array() else null
    }

    private fun FileChannel.readText(alphabet: TextAlphabet?): BookText {
        if (!isText(start())) throw FileProblem(DataError.File.Unsupported)
        if (size() > limits.textBytes) throw FileProblem(DataError.File.TooLarge)
        return readText(readFully(0, size().toInt()).array(), alphabet)
    }

    private fun FileChannel.start(): ByteArray = readFully(0, minOf(size(), START_BYTES).toInt()).array()

    private suspend fun BookFiles.checkEpub() {
        val problem = when {
            Url(CONTAINER) !in entries -> DataError.File.Unsupported
            isProtected() -> DataError.File.Protected
            else -> null
        }
        if (problem != null) throw FileProblem(problem)
    }

    /** Fonts may be mixed up to protect them. Readium can read those, but no other locked file. */
    private suspend fun BookFiles.isProtected(): Boolean {
        val list = get(checkNotNull(Url(ENCRYPTION))) ?: return false
        val bytes = list.read().getOrElse { throw FileProblem(it.toFileError()) }
        return Jsoup.parse(bytes.inputStream(), null, "", Parser.xmlParser()).allElements
            .filter { it.normalName().substringAfterLast(':') == "encryptionmethod" }
            .any {
                it.parent()?.normalName()?.substringAfterLast(':') == "encrypteddata" &&
                    it.attr("Algorithm") !in MIXED_FONTS
            }
    }

    private fun FileChannel.startsWith(start: ByteArray): Boolean =
        size() >= start.size && readFully(0, start.size).array().contentEquals(start)

    private fun Error.toFileError(): DataError.File {
        val causes = generateSequence(this) { it.cause }.toList()
        val problem = causes.firstNotNullOfOrNull { (it as? ThrowableError<*>)?.throwable as? FileProblem }
        return when {
            problem != null -> problem.error
            causes.any { it is ReadError.OutOfMemory } -> DataError.File.TooLarge
            else -> DataError.File.Damaged
        }
    }

    private companion object {
        val START_OF_ZIP = "PK\u0003\u0004".toByteArray()
        const val START_BYTES = 4096L
        const val CONTAINER = "META-INF/container.xml"
        const val ENCRYPTION = "META-INF/encryption.xml"

        val MIXED_FONTS = setOf("http://www.idpf.org/2008/embedding", "http://ns.adobe.com/pdf/enc#RC")

        val EPUB = Format(
            FormatSpecification(Specification.Zip, Specification.Epub),
            MediaType.EPUB,
            FileExtension("epub"),
        )
    }
}
