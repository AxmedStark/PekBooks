package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.ReadingPlaceDao
import az.pekstudios.pekbooks.core.database.ReadingPlaceEntity
import az.pekstudios.pekbooks.core.domain.repository.ReadingPlaceRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.ReadingPlace
import timber.log.Timber
import javax.inject.Inject

internal class ReadingPlaceRepositoryImpl @Inject constructor(private val dao: ReadingPlaceDao) :
    ReadingPlaceRepository {

    override suspend fun find(id: BookId): ReadingPlace? = try {
        dao.find(id.key)?.let { ReadingPlace(it.position, it.progress) }
    } catch (e: SQLException) {
        Timber.w(e, "The last place could not be read")
        null
    }

    override suspend fun save(id: BookId, place: ReadingPlace) = try {
        dao.save(ReadingPlaceEntity(id.key, place.position, place.progress))
    } catch (e: SQLException) {
        Timber.w(e, "The last place could not be saved")
    }
}
