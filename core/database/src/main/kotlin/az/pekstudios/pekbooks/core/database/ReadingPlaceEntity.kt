package az.pekstudios.pekbooks.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_place")
data class ReadingPlaceEntity(
    @PrimaryKey val bookId: String,
    /** Written and understood by the reader. */
    val position: String,
    /** From 0 to 1, so that a list can show how far a book is read without opening its file. */
    val progress: Double?,
)
