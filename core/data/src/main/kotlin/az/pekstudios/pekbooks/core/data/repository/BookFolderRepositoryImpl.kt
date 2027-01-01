package az.pekstudios.pekbooks.core.data.repository

import android.content.Context
import android.database.SQLException
import androidx.core.net.toUri
import az.pekstudios.pekbooks.core.data.book.isBook
import az.pekstudios.pekbooks.core.data.book.sourceOf
import az.pekstudios.pekbooks.core.data.book.titleOf
import az.pekstudios.pekbooks.core.database.BookDao
import az.pekstudios.pekbooks.core.domain.repository.BookFolderRepository
import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.map
import az.pekstudios.platform.files.NaturalOrder
import az.pekstudios.platform.otherapps.ChosenFolder
import az.pekstudios.platform.otherapps.FolderFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

internal class BookFolderRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: BookDao,
) : BookFolderRepository {

    private class Found(val source: String, val book: FolderBook)

    private val folder = ChosenFolder(context)

    override suspend fun choose(address: String): PekResult<Unit> =
        withContext(Dispatchers.IO) { folder.choose(address.toUri()) }

    override suspend fun remove() = withContext(Dispatchers.IO) { folder.remove() }

    override fun books(): Flow<PekResult<List<FolderBook>?>> = flow { emit(filesOfTheFolder()) }
        .combine(openedFiles()) { files, opened ->
            files.map { found -> found?.filter { it.source !in opened }?.map { it.book } }
        }
        .flowOn(Dispatchers.IO)

    private fun filesOfTheFolder(): PekResult<List<Found>?> = folder.files(::isBook).map { files ->
        files?.sortedWith(compareBy(NaturalOrder) { it.name })?.map { it.toFound() }
    }

    private fun FolderFile.toFound() = Found(sourceOf(address), FolderBook(address.toString(), titleOf(name)))

    /** When it can't be read, an opened book is in both lists. That is better than no folder. */
    private fun openedFiles(): Flow<Set<String>> = flow { dao.sources().collect { emit(it.toSet()) } }
        .catch { e ->
            if (e !is SQLException) throw e
            Timber.w(e, "The opened files could not be read")
            emit(emptySet())
        }
}
