package az.pekstudios.pekbooks.core.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/** Lets at most one request start in every [gapMs]. The others wait for their turn. */
internal class RequestGap(
    private val gapMs: Long,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
    private val sleep: (Long) -> Unit = Thread::sleep,
) : Interceptor {

    /** When the next request may start. */
    private var nextStart = Long.MIN_VALUE

    override fun intercept(chain: Interceptor.Chain): Response {
        val wait = takeTurn()
        if (wait > 0) sleep(wait)
        if (chain.call().isCanceled()) throw IOException("Canceled")
        return chain.proceed(chain.request())
    }

    @Synchronized
    private fun takeTurn(): Long {
        val now = now()
        val start = maxOf(now, nextStart)
        nextStart = start + gapMs
        return start - now
    }
}
