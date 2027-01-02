package az.pekstudios.pekbooks.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekbooks.core.model.Book
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.FolderBook
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.component.PekOutlinedButton
import az.pekstudios.platform.ui.theme.PekTheme

/** File apps give books many different types, so the user can choose any file and learns what is wrong with it. */
private val ANY_FILE = arrayOf("*/*")

/** What can be done on the first screen. */
internal class HomeActions(
    val onSearchClick: () -> Unit = {},
    val onOpenClick: () -> Unit = {},
    val onBookClick: (BookId) -> Unit = {},
    /** Gets the address of a file that was not opened yet. */
    val onFileChosen: (String) -> Unit = {},
    val onRemove: (BookId) -> Unit = {},
    val folder: FolderActions = FolderActions(),
)

internal class FolderActions(
    val onChooseClick: () -> Unit = {},
    val onRemove: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRefresh: () -> Unit = {},
)

/** [onFileChosen] gets the address of a single file. */
@Composable
fun HomeScreen(
    onBookClick: (BookId) -> Unit,
    onFileChosen: (String) -> Unit,
    onSearchClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Both get null when the user left without choosing.
    val filePicker = rememberLauncherForActivityResult(OpenDocument()) { file ->
        if (file != null) onFileChosen(file.toString())
    }
    val folderPicker = rememberLauncherForActivityResult(OpenDocumentTree()) { folder ->
        if (folder != null) viewModel.chooseFolder(folder.toString())
    }
    HomeContent(
        uiState = uiState,
        actions = HomeActions(
            onSearchClick = onSearchClick,
            onOpenClick = { filePicker.launch(ANY_FILE) },
            onBookClick = onBookClick,
            onFileChosen = onFileChosen,
            onRemove = viewModel::remove,
            folder = FolderActions(
                onChooseClick = { folderPicker.launch(null) },
                onRemove = viewModel::removeFolder,
                onRetry = viewModel::retryFolder,
                onRefresh = viewModel::refreshFolder,
            ),
        ),
    )
}

@Composable
internal fun HomeContent(uiState: HomeUiState, actions: HomeActions) {
    val books = uiState.books
    when {
        books == null -> PekLoadingView()
        books.isNotEmpty() || uiState.folder.isChosen -> MyBooks(books, uiState.folder, actions)
        uiState.folder.isLoading -> PekLoadingView()
        else -> NoBooks(actions)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyBooks(books: List<Book>, folder: FolderUiState, actions: HomeActions) {
    var keyToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    var isFolderToRemove by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { MyBooksBar(actions) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = folder.isRefreshing,
            onRefresh = actions.folder.onRefresh,
            modifier = Modifier.padding(padding),
        ) {
            BookList(
                books = books,
                folder = folder,
                actions = actions,
                onRemoveClick = { keyToRemove = it.key },
                onRemoveFolderClick = { isFolderToRemove = true },
            )
        }
    }

    books.find { it.id.key == keyToRemove }?.let { book ->
        RemoveBookDialog(book, onRemove = { actions.onRemove(book.id) }, onClose = { keyToRemove = null })
    }
    if (isFolderToRemove) {
        RemoveFolderDialog(onRemove = actions.folder.onRemove, onClose = { isFolderToRemove = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyBooksBar(actions: HomeActions) = TopAppBar(
    title = { Text(stringResource(R.string.my_books)) },
    actions = {
        IconButton(onClick = actions.onSearchClick) {
            Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.find_books))
        }
        IconButton(onClick = actions.onOpenClick) {
            Icon(Icons.Outlined.FileOpen, contentDescription = stringResource(R.string.open_book))
        }
        IconButton(onClick = actions.folder.onChooseClick) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = stringResource(R.string.choose_folder))
        }
    },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
)

@Composable
private fun NoBooks(actions: HomeActions) {
    Column(
        // The text is long for a small phone with large letters.
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(R.string.app_title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineLarge,
        )
        PekEmptyView(stringResource(R.string.no_books))
        PekButton(stringResource(R.string.open_book), onClick = actions.onOpenClick)
        PekButton(stringResource(R.string.choose_folder), onClick = actions.folder.onChooseClick)
        PekOutlinedButton(stringResource(R.string.find_books), onClick = actions.onSearchClick)
    }
}

@Preview
@Composable
internal fun NoBooksPreview() = PekTheme { HomeContent(HomeUiState(books = emptyList()), HomeActions()) }

@Preview
@Composable
internal fun MyBooksPreview() = PekTheme {
    val books = listOf(
        Book(BookId("1"), "The Space Duck", "Ann Frog", progress = 0.37),
        Book(
            BookId("2"),
            "The Space Duck and the very long way home through all the stars there are",
            "Ann Frog, Ben Toad",
        ),
        Book(BookId("3"), "duck-notes", progress = 0.0),
    )
    HomeContent(HomeUiState(books), HomeActions())
}

@Preview
@Composable
internal fun FolderPreview() = PekTheme {
    val books = listOf(Book(BookId("1"), "The Space Duck", "Ann Frog", progress = 0.37))
    val folder = listOf(FolderBook("2", "Space Duck 2"), FolderBook("3", "Space Duck 10"))
    HomeContent(HomeUiState(books, FolderUiState(folder)), HomeActions())
}
