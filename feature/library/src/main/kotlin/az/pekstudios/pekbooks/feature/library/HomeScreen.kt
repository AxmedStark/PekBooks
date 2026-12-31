package az.pekstudios.pekbooks.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.theme.PekTheme

/** File apps give books many different types, so the user can choose any file and learns what is wrong with it. */
private val ANY_FILE = arrayOf("*/*")

/** [onFileChosen] gets the address of a single file. */
@Composable
fun HomeScreen(onFileChosen: (String) -> Unit) {
    val filePicker = rememberLauncherForActivityResult(OpenDocument()) { file ->
        // Null when the user left without choosing one.
        if (file != null) onFileChosen(file.toString())
    }
    HomeContent(onOpenClick = { filePicker.launch(ANY_FILE) })
}

@Composable
internal fun HomeContent(onOpenClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.my_books),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineLarge,
        )
        PekEmptyView(stringResource(R.string.no_books))
        PekButton(stringResource(R.string.open_book), onClick = onOpenClick)
    }
}

@Preview
@Composable
internal fun HomePreview() = PekTheme { HomeContent {} }
