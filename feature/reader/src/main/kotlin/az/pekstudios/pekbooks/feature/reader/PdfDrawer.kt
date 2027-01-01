package az.pekstudios.pekbooks.feature.reader

import android.graphics.Bitmap
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.pdf.PdfFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Draws one page after the other. A page that is swiped away before its turn is not drawn at all. */
internal class PdfDrawer(private val pdf: PdfFile) {

    private val turn = Mutex()

    suspend fun draw(index: Int, width: Int): PekResult<Bitmap> = turn.withLock {
        withContext(Dispatchers.IO) { pdf.readPage(index, width) }
    }
}
