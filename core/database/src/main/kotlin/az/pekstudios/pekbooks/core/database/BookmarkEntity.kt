package az.pekstudios.pekbooks.core.database

import androidx.room.Entity

@Entity(tableName = "bookmark", primaryKeys = ["bookId", "position"])
data class BookmarkEntity(
    val bookId: String,
    /** Written and understood by the reader. */
    val position: String,
    val title: String?,
    /** From 0 to 1. */
    val progress: Double,
)
