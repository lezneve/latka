package app.universal.patch.manager.ui.component.patcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.patcher.worker.PatchTimeReport

private const val SHOWN = 5

@Composable
fun PatchTimeCard(report: PatchTimeReport) {
    val slowest = report.patches.first().second.coerceAtLeast(1L)
    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.patch_time_title), style = MaterialTheme.typography.titleMedium)
            report.patches.take(SHOWN).forEach { (name, millis) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row {
                        Text(name, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.patch_time_seconds, millis / 1000f),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    LinearProgressIndicator(
                        progress = { millis.toFloat() / slowest },
                        modifier = Modifier.fillMaxWidth(),
                        drawStopIndicator = {}
                    )
                }
            }
            Text(
                stringResource(
                    R.string.patch_time_note,
                    report.patches.sumOf { it.second } / 1000f, report.patches.size, report.deferred
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
