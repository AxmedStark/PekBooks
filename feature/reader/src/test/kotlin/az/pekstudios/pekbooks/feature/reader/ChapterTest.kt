package az.pekstudios.pekbooks.feature.reader

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.LocalizedString
import org.readium.r2.shared.publication.Manifest
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Url
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChapterTest {

    @Test
    fun `parts come right after their chapter, one step deeper`() {
        val book = bookWith(link("One", link("One A", link("Deep")), link("One B")), link("Two"))

        assertThat(book.chapters().map { it.title to it.depth })
            .containsExactly("One" to 0, "One A" to 1, "Deep" to 2, "One B" to 1, "Two" to 0).inOrder()
    }

    @Test
    fun `a chapter without a name is left out, but not its parts`() {
        val book = bookWith(link(" ", link("Part")), link(null))

        assertThat(book.chapters().map { it.title }).containsExactly("Part")
    }

    @Test
    fun `a book without a contents list has no chapters`() {
        assertThat(bookWith().chapters()).isEmpty()
    }

    private fun bookWith(vararg contents: Link): Publication {
        val about = Metadata(localizedTitle = LocalizedString("Duck"))
        return Publication(Manifest(metadata = about, tableOfContents = contents.toList()))
    }

    private fun link(title: String?, vararg children: Link) =
        Link(checkNotNull(Url("1.xhtml")), title = title, children = children.toList())
}
