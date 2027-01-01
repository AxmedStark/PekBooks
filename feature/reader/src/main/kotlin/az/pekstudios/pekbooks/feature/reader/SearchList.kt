package az.pekstudios.pekbooks.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.platform.ui.component.PekBackButton
import az.pekstudios.platform.ui.theme.PekTheme
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType

private const val PERCENT = 100

/** Signs of the text around the words. About three lines on a phone. */
private const val SIGNS_BEFORE = 40
private const val SIGNS_AFTER = 80

@Composable
internal fun SearchButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.Filled.Search,
            contentDescription = stringResource(R.string.search),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Covers the book. Shows the places that have the words of the user. */
@Composable
internal fun SearchList(
    state: SearchUiState,
    listState: LazyListState,
    onSearch: (String) -> Unit,
    onFoundClick: (Locator) -> Unit,
    onCloseClick: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
            SearchBar(state.text, onSearch, onCloseClick)
            if (state.isSearching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (state.text.isNotEmpty() && state.found.isEmpty() && !state.isSearching) {
                Message(stringResource(R.string.nothing_found, state.text))
            }
            LazyColumn(state = listState) {
                if (state.found.size == MAX_FOUND) {
                    item { Message(stringResource(R.string.found_limit, MAX_FOUND)) }
                }
                items(state.found) { FoundRow(it, onFoundClick) }
            }
        }
    }
}

@Composable
private fun SearchBar(searched: String, onSearch: (String) -> Unit, onCloseClick: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(searched) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Not over the places that are there already.
    LaunchedEffect(Unit) { if (searched.isEmpty()) focus.requestFocus() }

    Row(modifier = Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
        PekBackButton(onClick = onCloseClick)
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f).focusRequester(focus),
            placeholder = { Text(stringResource(R.string.search_in_book)) },
            trailingIcon = {
                if (text.isNotEmpty()) {
                    ClearButton {
                        text = ""
                        onSearch("")
                        focus.requestFocus()
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions {
                onSearch(text)
                if (text.isNotBlank()) focusManager.clearFocus()
            },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search))
    }
}

@Composable
private fun Message(text: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun FoundRow(place: Locator, onClick: (Locator) -> Unit) {
    val snippet = remember(place) { place.toSnippet() }
    val foundStyle = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(place) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                append(snippet.before)
                withStyle(foundStyle) { append(snippet.found) }
                append(snippet.after)
            },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(modifier = Modifier.padding(top = 2.dp)) {
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            val style = MaterialTheme.typography.bodyMedium
            Text(place.title.orEmpty(), Modifier.weight(1f).padding(end = 16.dp), color, style = style, maxLines = 1)
            place.locations.totalProgression?.let {
                Text(stringResource(R.string.percent, (it * PERCENT).toInt()), color = color, style = style)
            }
        }
    }
}

/** The words that were found, and a little of the text around them. */
internal data class Snippet(val before: String, val found: String, val after: String)

internal fun Locator.toSnippet(): Snippet {
    val before = text.before.orEmpty().inOneLine()
    val after = text.after.orEmpty().inOneLine()
    return Snippet(
        // Cut between words where there are any. Chinese has no spaces.
        before = if (before.length > SIGNS_BEFORE) "…" + before.takeLast(SIGNS_BEFORE).substringAfter(' ') else before,
        found = text.highlight.orEmpty().inOneLine(),
        after = if (after.length > SIGNS_AFTER) after.take(SIGNS_AFTER).substringBeforeLast(' ') + "…" else after,
    )
}

private fun String.inOneLine(): String = replace(Regex("\\s+"), " ")

@Preview
@Composable
internal fun SearchListPreview() = PekTheme {
    fun place(chapter: String, progress: Double, before: String, after: String) = Locator(
        checkNotNull(Url("c1.xhtml")),
        MediaType.XHTML,
        chapter,
        Locator.Locations(totalProgression = progress),
        Locator.Text(before = before, highlight = "duck", after = after),
    )
    val found = listOf(
        place("The egg", progress = 0.12, before = "Nobody knew that there was a ", after = " in the egg."),
        place("The first flight", progress = 0.374, before = "“Higher!” said the little ", after = ", and it flew."),
        place(
            "Home",
            progress = 0.8,
            before = "On the third day the ",
            after = " saw a small blue star and turned around.",
        ),
    )
    SearchList(SearchUiState("duck", found), rememberLazyListState(), {}, {}, {})
}
