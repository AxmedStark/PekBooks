@file:OptIn(ExperimentalReadiumApi::class)

package az.pekstudios.pekbooks.core.book

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.search.search
import org.readium.r2.shared.util.Try

/** The places that have [text], chapter by chapter, as soon as they are found. */
fun Publication.find(text: String): Flow<List<Locator>> = flow {
    if (text.isBlank()) return@flow
    val chapters = search(text.trim()) ?: return@flow
    try {
        // A chapter that can't be read must not hide what the others have. The search is already past it.
        repeat(readingOrder.size + 1) {
            when (val chapter = chapters.next()) {
                is Try.Success -> emit((chapter.value ?: return@flow).locators)
                is Try.Failure -> Unit
            }
        }
    } finally {
        chapters.close()
    }
}.flowOn(Dispatchers.Default)
