package az.pekstudios.pekbooks.feature.library

import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.pekbooks.core.testing.repository.FakeBookFolderRepository
import az.pekstudios.pekbooks.core.testing.repository.FakeBookRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val books = FakeBookRepository()
    private val folders = FakeBookFolderRepository().apply { this.folders["my folder"] = listOf(TOAD) }
    private val viewModel by lazy { HomeViewModel(books, folders) }

    @Test
    fun `it starts without knowing the books, then shows them until they are removed`() = runTest {
        assertThat(viewModel.uiState.value.books).isNull()

        books.all.value = listOf(DUCK, FROG)
        assertThat(viewModel.uiState.mapNotNull { it.books }.first()).containsExactly(DUCK, FROG).inOrder()

        viewModel.remove(DUCK.id)
        assertThat(viewModel.uiState.first { it.books?.size == 1 }.books).containsExactly(FROG)
    }

    @Test
    fun `a chosen folder shows its books until it is removed`() = runTest {
        assertThat(folder { !it.isLoading }.isChosen).isFalse()

        viewModel.chooseFolder("my folder")
        assertThat(folder { it.isChosen }).isEqualTo(FolderUiState(listOf(TOAD)))

        viewModel.removeFolder()
        assertThat(folder { !it.isChosen }).isEqualTo(FolderUiState())
    }

    @Test
    fun `a folder that can't be read says why, and can be tried again`() = runTest {
        folders.result.value = UNAVAILABLE
        assertThat(folder { it.isChosen }.error).isEqualTo(DataError.File.Unavailable)

        folders.result.value = null
        viewModel.retryFolder()
        assertThat(folder { it.error == null }.isLoading).isTrue()

        folders.result.value = PekResult.Success(listOf(TOAD))
        assertThat(folder { !it.isLoading }.books).containsExactly(TOAD)
    }

    @Test
    fun `a folder that Android does not give says so`() = runTest {
        folders.failure = UNAVAILABLE

        viewModel.chooseFolder("my folder")

        assertThat(folder { it.isChosen }.error).isEqualTo(DataError.File.Unavailable)
    }

    @Test
    fun `a refresh looks again, and the books stay meanwhile`() = runTest {
        folders.result.value = PekResult.Success(listOf(TOAD))
        folder { it.isChosen }
        folders.result.value = null

        viewModel.refreshFolder()
        assertThat(folder { it.isRefreshing }.books).containsExactly(TOAD)
        assertThat(folders.looks).isEqualTo(2)

        folders.result.value = PekResult.Success(emptyList())
        assertThat(folder { !it.isRefreshing }.books).isEmpty()
    }

    private suspend fun folder(isExpected: (FolderUiState) -> Boolean) =
        viewModel.uiState.first { it.books != null && isExpected(it.folder) }.folder

    private companion object {
        val DUCK = Book(BookId("duck"), "Duck")
        val FROG = Book(BookId("frog"), "Frog")
        val TOAD = FolderBook("toad", "Toad")
        val UNAVAILABLE = PekResult.Failure(DataError.File.Unavailable)
    }
}
