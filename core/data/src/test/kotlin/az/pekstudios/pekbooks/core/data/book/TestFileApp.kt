package az.pekstudios.pekbooks.core.data.book

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import org.robolectric.Robolectric
import java.io.File
import java.io.FileNotFoundException

/** Stands for the file app of the phone, which gives out the user's files. */
internal class TestFileApp : ContentProvider() {

    /** Happens while another app asks for a file. */
    var onQuestion: () -> Unit = {}
    private val files = mutableMapOf<String, ByteArray>()

    fun addFile(name: String, bytes: ByteArray): String {
        files[name] = bytes
        return addressOf(name)
    }

    fun removeFile(name: String) {
        files.remove(name)
    }

    fun addressOf(name: String) = "content://$AUTHORITY/$name"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        onQuestion()
        val bytes = files[uri.lastPathSegment] ?: throw FileNotFoundException()
        val file = File.createTempFile("book", null).apply {
            deleteOnExit()
            writeBytes(bytes)
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0

    companion object {
        private const val AUTHORITY = "az.pekstudios.test.files"

        fun start(): TestFileApp = Robolectric.buildContentProvider(TestFileApp::class.java).create(AUTHORITY).get()
    }
}
