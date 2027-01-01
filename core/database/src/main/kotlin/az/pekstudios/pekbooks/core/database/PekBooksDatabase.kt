package az.pekstudios.pekbooks.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ReadingPlaceEntity::class,
        BookEntity::class,
        BookSourceEntity::class,
        BookmarkEntity::class,
        TextAlphabetEntity::class,
    ],
    version = 5,
    exportSchema = true,
    // Room writes these itself from the files in schemas/.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class PekBooksDatabase : RoomDatabase() {
    abstract fun readingPlaceDao(): ReadingPlaceDao
    abstract fun bookDao(): BookDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun textAlphabetDao(): TextAlphabetDao
}
