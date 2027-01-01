package az.pekstudios.pekbooks.core.domain.repository

import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.Flow

/** The one folder on the phone where the user keeps books. */
interface BookFolderRepository {

    /** Takes the place of the folder before. [address] comes from Android's folder picker. */
    suspend fun choose(address: String): PekResult<Unit>

    /** Only the app forgets it. The files stay. */
    suspend fun remove()

    /**
     * Looks once what is in the folder, also in the folders inside it. Null when no folder is chosen.
     * A book leaves the list when it is opened, and comes back when it is removed from "My books".
     */
    fun books(): Flow<PekResult<List<FolderBook>?>>
}
