package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.ReadingLook
import kotlinx.coroutines.flow.Flow

/** One look for all books. A problem here never stops the reading. */
interface ReadingLookRepository {

    val look: Flow<ReadingLook>

    suspend fun save(look: ReadingLook)
}
