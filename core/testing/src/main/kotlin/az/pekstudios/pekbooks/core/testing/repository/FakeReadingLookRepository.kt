package az.pekstudios.pekbooks.core.testing.repository

import az.pekstudios.pekbooks.core.domain.repository.ReadingLookRepository
import az.pekstudios.pekbooks.core.model.ReadingLook
import kotlinx.coroutines.flow.MutableStateFlow

class FakeReadingLookRepository : ReadingLookRepository {

    override val look = MutableStateFlow(ReadingLook())

    override suspend fun save(look: ReadingLook) {
        this.look.value = look
    }
}
