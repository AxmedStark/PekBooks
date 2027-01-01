package az.pekstudios.pekbooks.core.data.book

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import org.robolectric.Robolectric
import java.io.File
import java.io.FileNotFoundException

/** Stands for the file app of the phone, with one folder that the user can choose. */
internal class TestFolderApp : ContentProvider() {

    private val files = linkedMapOf<String, ByteArray>()

    fun addFile(name: String, bytes: ByteArray = ByteArray(0)) {
        files[name] = bytes
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val bytes = files[DocumentsContract.getDocumentId(uri)] ?: throw FileNotFoundException()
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
    ): Cursor? {
        if (DocumentsContract.getDocumentId(uri) != FOLDER) return null
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        return MatrixCursor(columns).apply {
            files.keys.forEach { addRow(arrayOf(it, it, "application/octet-stream")) }
        }
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0

    companion object {
        private const val AUTHORITY = "az.pekstudios.test.folder"
        private const val FOLDER = "books"

        /** What Android's folder picker answers. */
        val address: String = DocumentsContract.buildTreeDocumentUri(AUTHORITY, FOLDER).toString()

        /** What Android's file picker answers for a file in the same folder. */
        fun addressOfFile(name: String): String = DocumentsContract.buildDocumentUri(AUTHORITY, name).toString()

        fun start(): TestFolderApp = Robolectric.buildContentProvider(TestFolderApp::class.java).create(AUTHORITY).get()
    }
}
