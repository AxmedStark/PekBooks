package az.pekstudios.pekbooks.core.data.book

import android.content.Context
import androidx.core.net.toUri
import az.pekstudios.pekbooks.core.book.BookFileOpener
import az.pekstudios.pekbooks.core.book.smallCover
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.otherapps.copyFile
import az.pekstudios.platform.otherapps.nameOf
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** A copy that is being made. */
private const val UNFINISHED = "new-"

/** What comes after the colon becomes a path, so it can only be a hash. */
private val COPY_ID = Regex("copy:([0-9a-f]{64})")

/** The list shows two lines. A harmful book could bring a whole novel. */
private const val LONGEST_TEXT = 200

private val ENDING = Regex("(?<=.)(\\.fb2)?\\.(epub|fb2|zip)$", RegexOption.IGNORE_CASE)

internal data class CopyLimits(
    val bytes: Long = 1024L * 1024 * 1024,
    /** The phone needs some space too. Not much more, or a small book could not open on a full phone. */
    val keepFree: Long = 100L * 1024 * 1024,
)

/**
 * The app's own copies of books that were opened one by one.
 *
 * A copy gets its real name, the hash of the file, only when it is complete and can be opened:
 * so a copy is there as a whole or not at all, and the same file only once.
 */
@Singleton
internal class BookCopies(
    private val context: Context,
    private val opener: BookFileOpener,
    private val covers: BookCovers,
    private val limits: CopyLimits,
) {

    @Inject
    constructor(@ApplicationContext context: Context, opener: BookFileOpener, covers: BookCovers) :
        this(context, opener, covers, CopyLimits())

    private val folder: File by lazy {
        File(context.filesDir, "books").apply {
            mkdirs()
            // Android ended the app in the middle of it.
            listFiles { file -> file.name.startsWith(UNFINISHED) }?.forEach { it.delete() }
        }
    }

    suspend fun find(id: BookId): PekResult<File> = withContext(Dispatchers.IO) {
        val copy = copyOf(id)
        if (copy?.isFile == true) PekResult.Success(copy) else UNAVAILABLE
    }

    /** Null when the book has none. */
    fun coverOf(id: BookId): File? = nameOf(id)?.let(covers::find)

    suspend fun remove(id: BookId) {
        withContext(Dispatchers.IO) {
            copyOf(id)?.delete()
            nameOf(id)?.let(covers::remove)
        }
    }

    /** Leaves nothing behind when it fails or is cancelled. */
    suspend fun add(address: String): PekResult<Book> = withContext(Dispatchers.IO) {
        val new = File(folder, "$UNFINISHED${UUID.randomUUID()}")
        val limit = minOf(limits.bytes, folder.usableSpace - limits.keepFree)
        try {
            context.contentResolver.copyFile(address.toUri(), new, limit, isWanted = { isActive })
                .flatMap { hash -> opener.open(new).flatMap { keep(new, hash, it, address) } }
        } finally {
            new.delete()
        }
    }

    /** Takes the place of an older copy of the same file. */
    private suspend fun keep(new: File, hash: String, content: Publication, address: String): PekResult<Book> = try {
        if (new.renameTo(File(folder, hash))) {
            content.smallCover()?.let { covers.save(hash, it) }
            PekResult.Success(toBook(content.metadata, BookId("copy:$hash"), address))
        } else {
            UNAVAILABLE
        }
    } finally {
        content.close()
    }

    private fun copyOf(id: BookId): File? = nameOf(id)?.let { File(folder, it) }

    private fun nameOf(id: BookId): String? = COPY_ID.matchEntire(id.key)?.groupValues?.get(1)

    /** Without a title in the file its name has to do. */
    private fun toBook(metadata: Metadata, id: BookId, address: String) = Book(
        id = id,
        title = metadata.title?.asLine() ?: context.contentResolver.nameOf(address.toUri()).replace(ENDING, ""),
        author = metadata.authors.joinToString { it.name.trim() }.asLine(),
    )

    private fun String.asLine(): String? = replace(WHITESPACE, " ").trim().take(LONGEST_TEXT).takeIf { it.isNotEmpty() }

    private companion object {
        val WHITESPACE = Regex("\\s+")
        val UNAVAILABLE = PekResult.Failure(DataError.File.Unavailable)
    }
}
