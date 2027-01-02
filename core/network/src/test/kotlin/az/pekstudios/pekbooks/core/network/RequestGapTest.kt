package az.pekstudios.pekbooks.core.network

import com.google.common.truth.Truth.assertThat
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.io.IOException

class RequestGapTest {

    private val server = MockWebServer()
    private var time = 5_000L
    private val waits = mutableListOf<Long>()
    private var duringWait: () -> Unit = {}
    private val client = OkHttpClient.Builder()
        .addInterceptor(
            RequestGap(gapMs = 1_000, now = { time }) {
                waits += it
                time += it
                duringWait()
            },
        )
        .build()

    @Before
    fun start() {
        server.start()
        repeat(4) { server.enqueue(MockResponse()) }
    }

    @After
    fun stop() = server.close()

    @Test
    fun `quick requests wait for their turn, the first one does not`() {
        call().execute().close()
        time += 300
        call().execute().close()
        call().execute().close()

        assertThat(waits).containsExactly(700L, 1_000L).inOrder()
    }

    @Test
    fun `after a pause nobody waits`() {
        call().execute().close()
        time += 1_000
        call().execute().close()

        assertThat(waits).isEmpty()
    }

    /** The user has typed something else meanwhile. */
    @Test
    fun `a request that nobody needs any more is not sent`() {
        call().execute().close()
        val late = call()
        duringWait = late::cancel

        assertThrows(IOException::class.java) { late.execute() }
        assertThat(server.requestCount).isEqualTo(1)
    }

    private fun call(): Call = client.newCall(Request.Builder().url(server.url("/")).build())
}
