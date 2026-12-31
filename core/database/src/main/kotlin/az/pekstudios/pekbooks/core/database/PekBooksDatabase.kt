package az.pekstudios.pekbooks.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ReadingPlaceEntity::class, BookEntity::class],
    version = 2,
    exportSchema = true,
    // Room writes these itself from the files in schemas/.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class PekBooksDatabase : RoomDatabase() {
    abstract fun readingPlaceDao(): ReadingPlaceDao
    abstract fun bookDao(): BookDao
}
