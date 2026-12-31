package az.pekstudios.pekbooks.feature.library

import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.testing.repository.FakeBookRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class OpenFileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val books = FakeBookRepository()
    private val viewModel = OpenFileViewModel(books)

    @Test
    fun `it starts without a book and without an error`() {
        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState())
    }

    @Test
    fun `the file is copied, and the copy is the book to read`() {
        viewModel.open(DUCK)

        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState(bookId = BookId("copy of $DUCK")))
    }

    /** The screen asks again after the phone is turned. */
    @Test
    fun `the same file is copied only once`() {
        repeat(2) { viewModel.open(DUCK) }

        assertThat(books.added).containsExactly(DUCK)
    }

    @Test
    fun `a file that can't be copied says why, and can be tried again`() {
        books.failure = PekResult.Failure(DataError.File.Unavailable)
        viewModel.open(DUCK)
        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState(error = DataError.File.Unavailable))

        books.failure = null
        viewModel.retry()

        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState(bookId = BookId("copy of $DUCK")))
    }

    private companion object {
        const val DUCK = "content://files.example/duck"
    }
}
