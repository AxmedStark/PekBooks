package az.pekstudios.pekbooks.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ReadingPlaceDao {

    @Query("SELECT * FROM reading_place WHERE bookId = :bookId")
    suspend fun find(bookId: String): ReadingPlaceEntity?

    @Upsert
    suspend fun save(place: ReadingPlaceEntity)
}
