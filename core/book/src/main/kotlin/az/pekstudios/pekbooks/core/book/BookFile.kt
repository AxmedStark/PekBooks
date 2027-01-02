package az.pekstudios.pekbooks.core.book

import az.pekstudios.platform.pdf.PdfFile
import org.readium.r2.shared.publication.Publication
import java.io.Closeable

/** An open book. Close it when nobody reads it any more. */
sealed interface BookFile : Closeable {

    /** Flows over the screen, in the look that the user chose. */
    class Text(
        val publication: Publication,
        /** A text file, whose alphabet is only a guess. */
        val isPlainText: Boolean = false,
    ) : BookFile {
        override fun close() = publication.close()
    }

    /** Has fixed pages, which are drawn as they are. */
    class Pdf(val pages: PdfFile) :
        BookFile,
        Closeable by pages
}
