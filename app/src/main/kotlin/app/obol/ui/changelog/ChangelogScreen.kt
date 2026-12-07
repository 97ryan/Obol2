@file:OptIn(ExperimentalMaterial3Api::class)

package app.obol.ui.changelog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.obol.BuildConfig
import app.obol.ObolApplication
import app.obol.R
import app.obol.data.changelog.Release
import app.obol.ui.util.longDate
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val releases by produceState<List<Release>?>(initialValue = null) {
        val repo = (context.applicationContext as ObolApplication).container.changelogRepository
        value = runCatching { repo.load() }.getOrDefault(emptyList())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.whats_new)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(releases.orEmpty(), key = { _, r -> r.version }) { index, release ->
                // Cards cascade in, each a beat after the one above.
                var visible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(40L * index.coerceAtMost(8)); visible = true }
                AnimatedVisibility(visible, enter = fadeIn() + slideInVertically { it / 6 }) {
                    ReleaseCard(release, isCurrent = release.version == BuildConfig.VERSION_NAME.removeSuffix("-debug"))
                }
            }
        }
    }
}

@Composable
private fun ReleaseCard(release: Release, isCurrent: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.version_x, release.version), style = MaterialTheme.typography.titleLarge)
                    val date = runCatching { longDate(LocalDate.parse(release.date)) }.getOrDefault(release.date)
                    Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isCurrent) SuggestionChip(onClick = {}, label = { Text(stringResource(R.string.installed)) })
            }
            release.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
            release.changes.forEach { change ->
                Row {
                    Text("•", modifier = Modifier.padding(end = 10.dp), color = MaterialTheme.colorScheme.primary)
                    Text(change, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
