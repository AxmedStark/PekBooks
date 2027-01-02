package az.pekstudios.pekbooks.core.data.repository

import android.database.SQLException
import az.pekstudios.pekbooks.core.database.TextAlphabetDao
import az.pekstudios.pekbooks.core.database.TextAlphabetEntity
import az.pekstudios.pekbooks.core.domain.repository.TextAlphabetRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.TextAlphabet
import timber.log.Timber
import javax.inject.Inject

internal class TextAlphabetRepositoryImpl @Inject constructor(private val dao: TextAlphabetDao) :
    TextAlphabetRepository {

    /** Another version of the app may have written an alphabet that this one does not know. */
    override suspend fun find(id: BookId): TextAlphabet? = try {
        dao.find(id.key)?.let { name -> TextAlphabet.entries.find { it.name == name } }
    } catch (e: SQLException) {
        Timber.w(e, "The alphabet could not be read")
        null
    }

    override suspend fun save(id: BookId, alphabet: TextAlphabet?) = try {
        if (alphabet == null) dao.remove(id.key) else dao.save(TextAlphabetEntity(id.key, alphabet.name))
    } catch (e: SQLException) {
        Timber.w(e, "The alphabet could not be saved")
    }
}
