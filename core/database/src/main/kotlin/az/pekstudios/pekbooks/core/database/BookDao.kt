package az.pekstudios.pekbooks.core.database

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** A book of the list, with how far it is read. */
data class BookRow(val id: String, val title: String, val author: String?, val progress: Double?)

@Dao
interface BookDao {

    /** The one that was opened last comes first. */
    @Query(
        "SELECT book.id, book.title, book.author, reading_place.progress FROM book " +
            "LEFT JOIN reading_place ON reading_place.bookId = book.id ORDER BY book.openedAs DESC",
    )
    fun all(): Flow<List<BookRow>>

    /** Counts as opened. */
    @Query(
        "INSERT OR REPLACE INTO book (id, title, author, openedAs) " +
            "VALUES (:id, :title, :author, (SELECT COALESCE(MAX(openedAs), 0) + 1 FROM book))",
    )
    suspend fun save(id: String, title: String, author: String?)

    @Query("UPDATE book SET openedAs = (SELECT MAX(openedAs) + 1 FROM book) WHERE id = :id")
    suspend fun markOpened(id: String)

    @Query("DELETE FROM book WHERE id = :id")
    suspend fun remove(id: String)

    /** The addresses of the files that the books of the list came from. */
    @Query("SELECT address FROM book_source WHERE bookId IN (SELECT id FROM book)")
    fun sources(): Flow<List<String>>

    /** A file that was replaced by another book belongs to the new one. */
    @Query("INSERT OR REPLACE INTO book_source (address, bookId) VALUES (:address, :bookId)")
    suspend fun saveSource(address: String, bookId: String)

    @Query("DELETE FROM book_source WHERE bookId = :bookId")
    suspend fun removeSources(bookId: String)
}
