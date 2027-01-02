package az.pekstudios.pekbooks.core.network

import az.pekstudios.pekbooks.core.network.remote.OpenLibraryApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** What Open Library allows an app that does not say who wrote it. */
private const val REQUEST_GAP_MS = 1_000L

/** When it is busy it needs about 11 seconds to say so, and the general client asks three times. */
private const val CALL_TIMEOUT_SECONDS = 40L

/** The general client comes from `:platform:network`. */
@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    @Provides
    @Singleton
    fun provideOpenLibraryApi(client: OkHttpClient): OpenLibraryApi =
        openLibraryApi(OpenLibraryApi.BASE_URL, client.forOpenLibrary())
}

internal fun openLibraryApi(baseUrl: String, client: OkHttpClient): OpenLibraryApi = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(client)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create(OpenLibraryApi::class.java)

/** Stays on this one site. The gap also counts when the general client asks again. */
internal fun OkHttpClient.forOpenLibrary(): OkHttpClient = newBuilder()
    .followRedirects(false)
    .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .addInterceptor(RequestGap(REQUEST_GAP_MS))
    .build()
