@file:OptIn(InternalReadiumApi::class)

package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import az.pekstudios.platform.files.SafeZip
import az.pekstudios.platform.files.ZipItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.readium.r2.shared.InternalReadiumApi
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.archive.ArchiveProperties
import org.readium.r2.shared.util.archive.archive
import org.readium.r2.shared.util.data.Container
import org.readium.r2.shared.util.data.ReadError
import org.readium.r2.shared.util.data.ReadTry
import org.readium.r2.shared.util.resource.InMemoryResource
import org.readium.r2.shared.util.resource.Resource
import java.io.IOException

/** The files inside an EPUB, for Readium. It gets nothing that breaks the [limits]. */
internal class BookFiles(private val zip: SafeZip, private val limits: BookLimits) : Container<Resource> {

    private val items: Map<Url, ZipItem>

    init {
        if (zip.items.size > limits.files) throw FileProblem(DataError.File.TooLarge)
        items = buildMap {
            zip.items.forEach { item ->
                // Without folders, and without names that point out of the book or pretend to be Readium's.
                if (!item.name.endsWith("/") && item.name.isInside() && !item.name.isReadium()) {
                    Url.fromDecodedPath(item.name)?.let { put(it, item) }
                }
            }
        }
    }

    private val allBytes = items.values.sumOf { it.pageBytes }

    override val entries: Set<Url> get() = items.keys

    override fun get(url: Url): Resource? {
        val item = items[url] ?: items[url.removeFragment().removeQuery()] ?: return null
        return InMemoryResource(sourceUrl = null, properties = lengthOf(item.countedBytes)) { read(item) }
    }

    override fun close() = zip.close()

    /** The zip may lie about it, or have a lot of pictures. */
    private val ZipItem.pageBytes: Long get() = size.coerceIn(0, limits.pageBytes.toLong())

    private val ZipItem.countedBytes: Long
        get() = if (allBytes > limits.countedBytes) pageBytes * limits.countedBytes / allBytes else pageBytes

    private suspend fun read(item: ZipItem): ReadTry<ByteArray> = withContext(Dispatchers.IO) {
        try {
            Try.success(zip.read(item, limits.fileBytes))
        } catch (e: IOException) {
            Try.failure(ReadError.Decoding(e))
        } catch (e: OutOfMemoryError) {
            Try.failure(ReadError.OutOfMemory(e))
        }
    }

    private fun String.isInside(): Boolean =
        !startsWith("/") && '\\' !in this && split('/').none { it == ".." || it.isEmpty() }

    private fun String.isReadium(): Boolean = removePrefix("./").startsWith(READIUM_FOLDER, ignoreCase = true)
}

/**
 * Readium needs the length of every page for the progress. Without this it would read and clean the
 * whole book on the main thread, every time it opens.
 */
internal fun lengthOf(bytes: Long) = Resource.Properties {
    archive = ArchiveProperties(entryLength = bytes, isEntryCompressed = true)
}
