package az.pekstudios.pekbooks.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "book")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String?,
    /** The book with the largest number was opened last. No time, because the clock of a phone can be changed. */
    val openedAs: Long,
)
