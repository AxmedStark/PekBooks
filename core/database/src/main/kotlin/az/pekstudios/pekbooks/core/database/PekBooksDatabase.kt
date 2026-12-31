package az.pekstudios.pekbooks.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ReadingPlaceEntity::class], version = 1, exportSchema = true)
abstract class PekBooksDatabase : RoomDatabase() {
    abstract fun readingPlaceDao(): ReadingPlaceDao
}
