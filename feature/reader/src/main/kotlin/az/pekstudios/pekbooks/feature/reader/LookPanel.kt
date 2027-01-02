package az.pekstudios.pekbooks.feature.reader

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekbooks.core.model.BookFont
import az.pekstudios.pekbooks.core.model.PageColors
import az.pekstudios.pekbooks.core.model.PageMargins
import az.pekstudios.pekbooks.core.model.ReadingLook
import az.pekstudios.pekbooks.core.model.TextAlphabet
import az.pekstudios.platform.ui.theme.PekTheme

@Composable
internal fun LookButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.Filled.FormatSize,
            contentDescription = stringResource(R.string.look),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Covers only the lower part, so that every change can be seen in the book at once. */
@Composable
internal fun LookPanel(
    look: ReadingLook,
    colors: PageColors,
    onLookChange: (ReadingLook) -> Unit,
    modifier: Modifier = Modifier,
    more: @Composable () -> Unit = {},
) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            TextSizeRow(look, onLookChange)
            Choice(R.string.font, BookFont.entries, look.font, { it.label }) { onLookChange(look.copy(font = it)) }
            Choice(R.string.colors, PageColors.entries, colors, { it.label }) { onLookChange(look.copy(colors = it)) }
            Choice(R.string.margins, PageMargins.entries, look.margins, { it.label }) {
                onLookChange(look.copy(margins = it))
            }
            more()
        }
    }
}

/** Null lets the app guess. */
@Composable
internal fun AlphabetChoice(chosen: TextAlphabet?, onChoose: (TextAlphabet?) -> Unit) =
    Choice(R.string.alphabet, listOf(null) + TextAlphabet.entries, chosen, { it.label }, onChoose)

@Composable
private fun TextSizeRow(look: ReadingLook, onLookChange: (ReadingLook) -> Unit) {
    LookRow(R.string.text_size) {
        IconButton(onClick = { onLookChange(look.smaller()) }, enabled = look.canBeSmaller) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.smaller_text))
        }
        Text(
            text = stringResource(R.string.percent, look.textSize),
            modifier = Modifier.widthIn(min = 56.dp),
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = { onLookChange(look.larger()) }, enabled = look.canBeLarger) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.larger_text))
        }
    }
}

@Composable
private fun <T> Choice(@StringRes title: Int, options: List<T>, chosen: T, label: (T) -> Int, onChoose: (T) -> Unit) {
    LookRow(title) {
        options.forEach { option ->
            FilterChip(
                selected = option == chosen,
                onClick = { onChoose(option) },
                label = { Text(stringResource(label(option))) },
            )
        }
    }
}

/** The options go under the title: next to it there is no space for them on a small phone or with large text. */
@Composable
private fun LookRow(@StringRes title: Int, options: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            stringResource(title),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) { options() }
    }
}

private val BookFont.label: Int
    get() = when (this) {
        BookFont.OF_THE_BOOK -> R.string.font_of_the_book
        BookFont.SERIF -> R.string.font_serif
        BookFont.SANS_SERIF -> R.string.font_sans_serif
    }

private val PageColors.label: Int
    get() = when (this) {
        PageColors.LIGHT -> R.string.colors_light
        PageColors.SEPIA -> R.string.colors_sepia
        PageColors.DARK -> R.string.colors_dark
    }

private val PageMargins.label: Int
    get() = when (this) {
        PageMargins.NARROW -> R.string.margins_narrow
        PageMargins.NORMAL -> R.string.margins_normal
        PageMargins.WIDE -> R.string.margins_wide
    }

private val TextAlphabet?.label: Int
    get() = when (this) {
        null -> R.string.alphabet_automatic
        TextAlphabet.UNICODE -> R.string.alphabet_unicode
        TextAlphabet.CYRILLIC_WINDOWS -> R.string.alphabet_cyrillic_windows
        TextAlphabet.CYRILLIC_KOI8 -> R.string.alphabet_cyrillic_koi8
        TextAlphabet.CYRILLIC_DOS -> R.string.alphabet_cyrillic_dos
        TextAlphabet.TURKISH -> R.string.alphabet_turkish
        TextAlphabet.CENTRAL_EUROPEAN -> R.string.alphabet_central_european
    }

@Preview
@Composable
internal fun LookPanelPreview() = PekTheme {
    LookPanel(ReadingLook(textSize = 120), PageColors.SEPIA, onLookChange = {})
}

@Preview
@Composable
internal fun LookPanelOfTextPreview() = PekTheme {
    LookPanel(ReadingLook(), PageColors.LIGHT, onLookChange = {}) {
        AlphabetChoice(TextAlphabet.CYRILLIC_WINDOWS, onChoose = {})
    }
}
