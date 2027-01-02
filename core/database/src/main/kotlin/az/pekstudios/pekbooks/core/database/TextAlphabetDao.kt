package az.pekstudios.pekbooks.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface TextAlphabetDao {

    @Query("SELECT alphabet FROM text_alphabet WHERE bookId = :bookId")
    suspend fun find(bookId: String): String?

    @Upsert
    suspend fun save(alphabet: TextAlphabetEntity)

    @Query("DELETE FROM text_alphabet WHERE bookId = :bookId")
    suspend fun remove(bookId: String)
}
