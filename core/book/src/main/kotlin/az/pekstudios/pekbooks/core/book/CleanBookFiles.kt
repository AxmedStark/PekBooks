package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.data.Container
import org.readium.r2.shared.util.data.ReadError
import org.readium.r2.shared.util.data.ReadTry
import org.readium.r2.shared.util.flatMap
import org.readium.r2.shared.util.mediatype.MediaType
import org.readium.r2.shared.util.resource.Resource
import org.readium.r2.shared.util.resource.TransformingContainer
import org.readium.r2.shared.util.resource.TransformingResource

/** The same files, but pages, drawings and styles go through [PageCleaner] first. */
internal fun Container<Resource>.cleaned(manifest: Manifest, limits: BookLimits): Container<Resource> {
    val links = manifest.readingOrder + manifest.resources
    val types = links.mapNotNull { link -> link.mediaType?.let { link.url().withoutPlace() to it } }.toMap()
    val chapters = manifest.readingOrder.mapTo(mutableSetOf()) { it.url().withoutPlace() }

    return TransformingContainer(this) { url: Url, resource: Resource ->
        val address = url.withoutPlace()
        CleanResource(resource, types[address], address.path.orEmpty(), address in chapters, limits)
    }
}

private fun Url.withoutPlace(): Url = removeFragment().removeQuery()

private class CleanResource(
    resource: Resource,
    private val type: MediaType?,
    private val path: String,
    private val isChapter: Boolean,
    private val limits: BookLimits,
) : TransformingResource(resource) {

    override suspend fun transform(data: ReadTry<ByteArray>): ReadTry<ByteArray> = data.flatMap { bytes ->
        val clean = cleanerFor(bytes)
        when {
            clean == null -> Try.success(bytes)
            bytes.size > limits.pageBytes -> Try.failure(ReadError.Decoding(FileProblem(DataError.File.TooLarge)))
            else -> Try.success(clean(bytes))
        }
    }

    /** A book may give a page the wrong type or name, so the content counts too. */
    private fun cleanerFor(bytes: ByteArray): ((ByteArray) -> ByteArray)? = when {
        isNamed("svg") || type?.matches(MediaType.SVG) == true -> PageCleaner::cleanDrawing

        type?.isHtml == true || isNamed("html", "xhtml", "htm", "xht", "xml") || bytes.looksLikePage() ->
            PageCleaner::cleanPage

        type?.matches(MediaType.CSS) == true || isNamed("css") -> { css ->
            cleanStyle(css.decodeToString()).toByteArray()
        }

        // Everything in the reading order is shown as a page, whatever it calls itself.
        isChapter && type?.isBitmap != true -> PageCleaner::cleanPage

        else -> null
    }

    private fun isNamed(vararg endings: String): Boolean = path.substringAfterLast('.', "").lowercase() in endings

    /** Skips the marks and zeros of other encodings, such as UTF-16. */
    private fun ByteArray.looksLikePage(): Boolean =
        asSequence().take(START_BYTES).firstOrNull { it > ' '.code.toByte() } == '<'.code.toByte()

    private companion object {
        const val START_BYTES = 256
    }
}
