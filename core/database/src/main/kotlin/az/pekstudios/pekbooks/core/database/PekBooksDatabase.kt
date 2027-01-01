package az.pekstudios.pekbooks.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ReadingPlaceEntity::class, BookEntity::class, BookSourceEntity::class, BookmarkEntity::class],
    version = 4,
    exportSchema = true,
    // Room writes these itself from the files in schemas/.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class PekBooksDatabase : RoomDatabase() {
    abstract fun readingPlaceDao(): ReadingPlaceDao
    abstract fun bookDao(): BookDao
    abstract fun bookmarkDao(): BookmarkDao
}
