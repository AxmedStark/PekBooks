package az.pekstudios.pekbooks.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A file of the user that was opened. The same book can lie in several places on the phone. */
@Entity(tableName = "book_source", indices = [Index("bookId")])
data class BookSourceEntity(@PrimaryKey val address: String, val bookId: String)
