package az.pekstudios.pekbooks.feature.library

import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.testing.repository.FakeBookRepository
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeBookRepository()
    private val viewModel = HomeViewModel(repository)

    @Test
    fun `it starts without knowing the books, then shows them until they are removed`() = runTest {
        assertThat(viewModel.books.value).isNull()

        repository.all.value = listOf(DUCK, FROG)
        assertThat(viewModel.books.filterNotNull().first()).containsExactly(DUCK, FROG).inOrder()

        viewModel.remove(DUCK.id)
        assertThat(viewModel.books.first { it?.size == 1 }).containsExactly(FROG)
    }

    private companion object {
        val DUCK = Book(BookId("duck"), "Duck")
        val FROG = Book(BookId("frog"), "Frog")
    }
}
