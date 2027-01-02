package az.pekstudios.pekbooks.core.network

import az.pekstudios.pekbooks.core.network.remote.FoundBookDto
import az.pekstudios.pekbooks.core.network.remote.FoundBooksDto
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

class OpenLibraryApiTest {

    private val server = MockWebServer()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `the found books are read from the answer`() = runBlocking<Unit> {
        answer(
            """{"numFound":471,"start":20,"q":"the hobbit","docs":[{"author_name":["J.R.R. Tolkien"],"cover_i":14627509,
            "edition_count":484,"first_publish_year":1937,"key":"/works/OL27482W","title":"The Hobbit"},{"new":1}]}""",
        )

        assertThat(api().search("the hobbit", page = 2)).isEqualTo(
            FoundBooksDto(
                count = 471,
                start = 20,
                books = listOf(
                    FoundBookDto("/works/OL27482W", "The Hobbit", listOf("J.R.R. Tolkien"), 1937, 14_627_509),
                    FoundBookDto(key = null, title = null),
                ),
            ),
        )
    }

    /** Without the list of fields the answer is many times larger. */
    @Test
    fun `only what the app shows is asked for`() = runBlocking<Unit> {
        answer("{}")

        api().search("Əli & Nino", page = 2)

        val url = server.takeRequest().url
        assertThat(url.encodedPath).isEqualTo("/search.json")
        assertThat(url.queryParameter("q")).isEqualTo("Əli & Nino")
        assertThat(url.queryParameter("page")).isEqualTo("2")
        assertThat(url.queryParameter("limit")).isEqualTo("20")
        assertThat(url.queryParameter("fields")).isEqualTo("key,title,author_name,first_publish_year,cover_i")
    }

    /** What the user searches for goes to this one site only. */
    @Test
    fun `an answer that points to another place is not followed`() {
        server.enqueue(MockResponse.Builder().code(302).addHeader("Location", "/other").build())
        answer("{}")

        assertThrows(HttpException::class.java) { runBlocking { api().search("duck", page = 1) } }
        assertThat(server.requestCount).isEqualTo(1)
    }

    /** When it is busy it needs about 11 seconds to say so, and the general client asks three times. */
    @Test
    fun `there is time for a slow server to say that it is busy`() {
        assertThat(OkHttpClient().forOpenLibrary().callTimeoutMillis).isEqualTo(40_000)
    }

    private fun answer(body: String) = server.enqueue(MockResponse.Builder().body(body).build())

    private fun api() = openLibraryApi(server.url("/").toString(), OkHttpClient().forOpenLibrary())
}
