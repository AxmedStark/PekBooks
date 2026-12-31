package az.pekstudios.pekbooks.core.data.book

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val QUALITY = 85

/** Small pictures for the list, so that it does not have to open every book. [name] is that of the copy. */
@Singleton
internal class BookCovers @Inject constructor(@ApplicationContext private val context: Context) {

    private val folder: File by lazy { File(context.filesDir, "covers").apply { mkdirs() } }

    fun find(name: String): File? = File(folder, name).takeIf { it.isFile }

    /** Without space on the phone there is no cover, but the book can be read. */
    fun save(name: String, cover: Bitmap) {
        val new = File(folder, "new-$name")
        try {
            val isComplete = new.outputStream().use { cover.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
            if (isComplete) new.renameTo(File(folder, name))
        } catch (e: IOException) {
            Timber.w(e, "The cover could not be saved")
        } finally {
            new.delete()
        }
    }

    fun remove(name: String) {
        File(folder, name).delete()
    }
}
