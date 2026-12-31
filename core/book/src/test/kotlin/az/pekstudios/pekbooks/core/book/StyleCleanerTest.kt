package az.pekstudios.pekbooks.core.book

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StyleCleanerTest {

    @Test
    fun `styles cannot hide an address`() {
        listOf(
            "url(https://spy.test/a)",
            "URL( \"HTTPS://spy.test/a\" )",
            "\\75 rl(https://spy.test/a)",
            "u\\rl(https://spy.test/a)",
            "url(\\68ttps://spy.test/a)",
            "url(https:image/spy.test/a)",
            "url(//spy.test/a",
            "@import 'https://spy.test/a'",
            "@\\69mport 'https://spy.test/a';",
        ).forEach { assertThat(cleanStyle(it)).doesNotContain("spy.test") }
    }

    @Test
    fun `styles of the book stay as they are`() {
        listOf(
            "@font-face { src: url(../fonts/a.ttf) }",
            "p { background: url('a.png') }",
            "p { background: url(data:image/png;base64,AAAA) }",
            "q::before { content: '\\201C' }",
            "q::before { content: '\\5c 75rl(' }",
            "q::before { content: '\\\\75 rl' }",
        ).forEach { assertThat(cleanStyle(it)).isEqualTo(it) }
    }

    @Test
    fun `a style cannot end its own element`() {
        assertThat(cleanStyle("a{}</style><p>")).doesNotContain("</style")
        assertThat(cleanStyle("'\\3c/style>'")).doesNotContain("</style")
    }

    @Test
    fun `signs that Readium cannot read are written in another way`() {
        assertThat(cleanStyle("p { background: url(map[2].png) }")).isEqualTo("p { background: url(map%5B2%5D.png) }")
        assertThat(cleanStyle("url('a\\[1\\5d.png')")).isEqualTo("url('a%5B1%5D.png')")
        assertThat(cleanStyle("a[href] { color: red }")).isEqualTo("a[href] { color: red }")
        assertThat(cleanStyle("url('data:image/svg+xml,{}')")).isEqualTo("url('data:image/svg+xml,{}')")
    }
}
