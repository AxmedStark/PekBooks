package az.pekstudios.pekbooks.core.book

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import az.pekstudios.platform.common.getOrNull
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.getOrElse

/** Enough for a list, on every phone. */
private const val COVER_WIDTH = 320

/** Real covers stay far below. A tiny file can claim to be a picture that no phone can hold. */
private const val MOST_PIXELS = 100_000_000L

/** Of the small picture. Only a very long and narrow one gets here. */
private const val MOST_SMALL_PIXELS = 1_000_000L

/** The cover, made small. Null when the book names none or it can't be shown: a book can be read without it. */
suspend fun BookFile.smallCover(): Bitmap? = when (this) {
    is BookFile.Text -> publication.smallCover()
    is BookFile.Pdf -> pages.readPage(0, COVER_WIDTH).getOrNull()?.takeIf { it.width * it.height <= MOST_SMALL_PIXELS }
}

private suspend fun Publication.smallCover(): Bitmap? {
    val file = linkWithRel("cover")?.let { get(it) }
    return file?.read()?.getOrElse { null }?.toSmallPicture()
}

private fun ByteArray.toSmallPicture(): Bitmap? {
    val options = BitmapFactory.Options()
    // Looks only at the size, so a harmful picture is refused before it takes any memory.
    options.inJustDecodeBounds = true
    BitmapFactory.decodeByteArray(this, 0, size, options)
    val pixels = options.outWidth.toLong() * options.outHeight
    if (options.outWidth <= 0 || options.outHeight <= 0 || pixels > MOST_PIXELS) return null

    // Android makes a picture 2, 4, 8 or more times smaller while it reads it, without loading all of it.
    var times = 1
    while (options.outWidth / (times * 2) >= COVER_WIDTH || pixels / times / times > MOST_SMALL_PIXELS) times *= 2
    options.inSampleSize = times
    options.inJustDecodeBounds = false
    return BitmapFactory.decodeByteArray(this, 0, size, options)
}
