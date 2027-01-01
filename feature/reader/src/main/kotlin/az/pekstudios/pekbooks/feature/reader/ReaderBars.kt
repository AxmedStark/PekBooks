package az.pekstudios.pekbooks.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.platform.ui.component.PekBackButton

private const val PERCENT = 100

@Composable
internal fun TitleBar(title: String, onBackClick: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PekBackButton(onClick = onBackClick)
        Text(
            text = title,
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleMedium,
        )
        action()
    }
}

@Composable
internal fun ContentsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            Icons.AutoMirrored.Filled.List,
            contentDescription = stringResource(R.string.contents),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** [progress] goes from 0 to 1. */
@Composable
internal fun ProgressBar(progress: Double, modifier: Modifier = Modifier) =
    BottomBar(stringResource(R.string.percent, (progress * PERCENT).toInt()), modifier)

@Composable
internal fun PageNumber(number: Int, pageCount: Int, modifier: Modifier = Modifier) =
    BottomBar(stringResource(R.string.page_of, number, pageCount), modifier)

@Composable
private fun BottomBar(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(12.dp),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
}
