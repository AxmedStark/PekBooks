package az.pekstudios.pekbooks.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.domain.repository.BookFolderRepository
import az.pekstudios.pekbooks.core.domain.repository.BookRepository
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

data class HomeUiState(
    /** Opened before. Null until the list is read from the phone. */
    val books: List<Book>? = null,
    val folder: FolderUiState = FolderUiState(),
)

data class FolderUiState(
    /** Not opened yet. Null when no folder is chosen, or it is not known yet. */
    val books: List<FolderBook>? = null,
    val isLoading: Boolean = false,
    /** The books on the screen stay meanwhile. */
    val isRefreshing: Boolean = false,
    val error: DataError? = null,
) {
    /** It can still be a folder that can't be read. */
    val isChosen get() = books != null || error != null
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val bookRepository: BookRepository,
    private val folderRepository: BookFolderRepository,
) : ViewModel() {

    private val folder = MutableStateFlow(FolderUiState())
    private var folderJob: Job? = null

    val uiState: StateFlow<HomeUiState> = combine(bookRepository.all, folder, ::HomeUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

    init {
        loadFolder()
    }

    fun remove(id: BookId) {
        viewModelScope.launch { bookRepository.remove(id) }
    }

    fun chooseFolder(address: String) = loadFolder { folderRepository.choose(address) }

    fun removeFolder() = loadFolder { PekResult.Success(folderRepository.remove()) }

    fun retryFolder() = loadFolder()

    /** Looks for new files. */
    fun refreshFolder() {
        folder.update { it.copy(isRefreshing = true) }
        launchFolder { PekResult.Success(Unit) }
    }

    private fun loadFolder(prepare: suspend () -> PekResult<Unit> = { PekResult.Success(Unit) }) {
        folder.value = FolderUiState(isLoading = true)
        launchFolder(prepare)
    }

    private fun launchFolder(prepare: suspend () -> PekResult<Unit>) {
        folderJob?.cancel()
        folderJob = viewModelScope.launch {
            when (val result = prepare()) {
                is PekResult.Success -> folderRepository.books().collect { folder.value = it.toUiState() }
                is PekResult.Failure -> folder.value = FolderUiState(error = result.error)
            }
        }
    }

    private fun PekResult<List<FolderBook>?>.toUiState() = when (this) {
        is PekResult.Success -> FolderUiState(books = data)
        is PekResult.Failure -> FolderUiState(error = error)
    }
}
