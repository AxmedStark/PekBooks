package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.BookFolderRepository
import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

class FakeBookFolderRepository : BookFolderRepository {

    /** What the phone answers. Null while it is still looking. */
    val result = MutableStateFlow<PekResult<List<FolderBook>?>?>(PekResult.Success(null))

    /** What is in the folders that can be chosen. */
    val folders = mutableMapOf<String, List<FolderBook>>()
    var failure: PekResult.Failure? = null

    /** How often the app looked into the folder. */
    var looks = 0

    override suspend fun choose(address: String): PekResult<Unit> = failure ?: run {
        result.value = PekResult.Success(folders.getValue(address))
        PekResult.Success(Unit)
    }

    override suspend fun remove() {
        result.value = PekResult.Success(null)
    }

    override fun books(): Flow<PekResult<List<FolderBook>?>> {
        looks++
        return result.filterNotNull()
    }
}
