package az.pekstudios.pekbooks.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Only for text files whose alphabet the user chose. */
@Entity(tableName = "text_alphabet")
data class TextAlphabetEntity(@PrimaryKey val bookId: String, val alphabet: String)
