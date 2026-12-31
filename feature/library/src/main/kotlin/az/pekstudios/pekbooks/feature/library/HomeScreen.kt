package az.pekstudios.pekbooks.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

/** File apps give books many different types, so the user can choose any file and learns what is wrong with it. */
private val ANY_FILE = arrayOf("*/*")

/** [onFileChosen] gets the address of a single file. */
@Composable
fun HomeScreen(
    onBookClick: (BookId) -> Unit,
    onFileChosen: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val filePicker = rememberLauncherForActivityResult(OpenDocument()) { file ->
        // Null when the user left without choosing one.
        if (file != null) onFileChosen(file.toString())
    }
    HomeContent(
        books = books,
        onOpenClick = { filePicker.launch(ANY_FILE) },
        onBookClick = onBookClick,
        onRemove = viewModel::remove,
    )
}

/** Without [books] they are still being read from the phone. */
@Composable
internal fun HomeContent(
    books: List<Book>?,
    onOpenClick: () -> Unit,
    onBookClick: (BookId) -> Unit,
    onRemove: (BookId) -> Unit,
) {
    when {
        books == null -> PekLoadingView()
        books.isEmpty() -> NoBooks(onOpenClick)
        else -> MyBooks(books, onOpenClick, onBookClick, onRemove)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyBooks(
    books: List<Book>,
    onOpenClick: () -> Unit,
    onBookClick: (BookId) -> Unit,
    onRemove: (BookId) -> Unit,
) {
    var keyToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_books)) },
                actions = {
                    IconButton(onClick = onOpenClick) {
                        Icon(Icons.Outlined.FileOpen, contentDescription = stringResource(R.string.open_book))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(books, key = { it.id.key }) { book ->
                BookCard(
                    book = book,
                    onClick = { onBookClick(book.id) },
                    onRemoveClick = { keyToRemove = book.id.key },
                )
            }
        }
    }

    books.find { it.id.key == keyToRemove }?.let { book ->
        RemoveBookDialog(book, onRemove = { onRemove(book.id) }, onClose = { keyToRemove = null })
    }
}

@Composable
private fun NoBooks(onOpenClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.app_title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineLarge,
        )
        PekEmptyView(stringResource(R.string.no_books))
        PekButton(stringResource(R.string.open_book), onClick = onOpenClick)
    }
}

@Preview
@Composable
internal fun NoBooksPreview() = PekTheme { HomeContent(emptyList(), {}, {}, {}) }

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
    HomeContent(books, {}, {}, {})
}
