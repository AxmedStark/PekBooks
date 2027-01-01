package az.pekstudios.pekbooks.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    /** In the order of the book. */
    @Query("SELECT * FROM bookmark WHERE bookId = :bookId ORDER BY progress")
    fun all(bookId: String): Flow<List<BookmarkEntity>>

    @Upsert
    suspend fun save(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmark WHERE bookId = :bookId AND position = :position")
    suspend fun remove(bookId: String, position: String)
}
