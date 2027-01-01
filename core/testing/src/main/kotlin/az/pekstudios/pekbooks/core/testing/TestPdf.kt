package az.pekstudios.pekbooks.core.testing

import android.app.Application
import android.content.ComponentName
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.pdf.process.IPageService
import org.robolectric.Shadows.shadowOf
import java.io.DataOutputStream

/** How every PDF starts. Nobody reads what comes after it, see [drawPdfs]. */
val TEST_PDF: ByteArray = "%PDF-1.7".toByteArray()

/** From now on every PDF has these pages, each one in one color and as high as it is wide. For Robolectric. */
fun drawPdfs(vararg colors: Int) {
    shadowOf(ApplicationProvider.getApplicationContext<Application>()).run {
        setBindServiceCallsOnServiceConnectedDirectly(true)
        setComponentNameAndServiceForBindService(ComponentName("pekbooks", "pdf"), TestPdfProcess(colors))
    }
}

/** How many PDF files are open at the moment. */
fun openPdfs(): Int = shadowOf(ApplicationProvider.getApplicationContext<Application>()).boundServiceConnections.size

/** Stands for the process that draws PDF files. */
private class TestPdfProcess(private val colors: IntArray) : IPageService.Stub() {

    override fun findPages(file: ParcelFileDescriptor, answer: ParcelFileDescriptor) = answer.write {
        writeInt(colors.size)
        colors.indices.forEach(::writeInt)
    }

    override fun readPage(file: ParcelFileDescriptor, position: Int, width: Int, answer: ParcelFileDescriptor) =
        answer.write {
            writeInt(width)
            writeInt(width)
            repeat(width * width) { writeInt(colors[position]) }
        }

    /** Nobody has to read at the same time, because a pipe of Robolectric has no limit. */
    private fun ParcelFileDescriptor.write(block: DataOutputStream.() -> Unit) =
        DataOutputStream(ParcelFileDescriptor.AutoCloseOutputStream(this).buffered()).use(block)
}
