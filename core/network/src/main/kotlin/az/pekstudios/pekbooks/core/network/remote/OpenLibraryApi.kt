package az.pekstudios.pekbooks.core.network.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/** Information about books, made by the readers of Open Library. */
interface OpenLibraryApi {

    /** [text] has at least 3 letters. The pages are counted from 1. Without the fields an answer is far larger. */
    @GET("search.json?limit=20&fields=key,title,author_name,first_publish_year,cover_i")
    suspend fun search(@Query("q") text: String, @Query("page") page: Int): FoundBooksDto

    companion object {
        const val BASE_URL = "https://openlibrary.org/"
    }
}

data class FoundBooksDto(
    /** How many there are on all pages. */
    @SerializedName("numFound") val count: Int?,
    /** How many come before this page. */
    @SerializedName("start") val start: Int?,
    @SerializedName("docs") val books: List<FoundBookDto?>?,
)

data class FoundBookDto(
    /** For example "/works/OL27482W". */
    @SerializedName("key") val key: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("author_name") val authors: List<String?>? = null,
    @SerializedName("first_publish_year") val year: Int? = null,
    @SerializedName("cover_i") val cover: Long? = null,
)
