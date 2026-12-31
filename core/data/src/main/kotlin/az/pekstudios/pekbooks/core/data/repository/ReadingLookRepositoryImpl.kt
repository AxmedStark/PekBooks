package az.pekstudios.pekbooks.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import az.pekstudios.pekbooks.core.domain.repository.ReadingLookRepository
import az.pekstudios.pekbooks.core.model.BookFont
import az.pekstudios.pekbooks.core.model.PageColors
import az.pekstudios.pekbooks.core.model.PageMargins
import az.pekstudios.pekbooks.core.model.ReadingLook
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject

private val TEXT_SIZE = intPreferencesKey("text_size")
private val FONT = stringPreferencesKey("font")
private val COLORS = stringPreferencesKey("colors")
private val MARGINS = stringPreferencesKey("margins")

internal class ReadingLookRepositoryImpl @Inject constructor(private val settings: DataStore<Preferences>) :
    ReadingLookRepository {

    override val look: Flow<ReadingLook> = settings.data
        .catch { error ->
            if (error !is IOException) throw error
            Timber.w(error, "The look could not be read")
            emit(emptyPreferences())
        }
        .map { it.toLook() }

    override suspend fun save(look: ReadingLook) {
        try {
            settings.edit {
                it[TEXT_SIZE] = look.textSize
                it[FONT] = look.font.name
                it[MARGINS] = look.margins.name
                val colors = look.colors
                if (colors == null) it.remove(COLORS) else it[COLORS] = colors.name
            }
        } catch (e: IOException) {
            Timber.w(e, "The look could not be saved")
        }
    }

    /** Another version of the app may have written values that this one does not know. */
    private fun Preferences.toLook(): ReadingLook {
        val normal = ReadingLook()
        return ReadingLook(
            textSize = (this[TEXT_SIZE] ?: normal.textSize)
                .coerceIn(ReadingLook.SMALLEST_TEXT, ReadingLook.LARGEST_TEXT),
            font = BookFont.entries.find { it.name == this[FONT] } ?: normal.font,
            colors = PageColors.entries.find { it.name == this[COLORS] },
            margins = PageMargins.entries.find { it.name == this[MARGINS] } ?: normal.margins,
        )
    }
}
