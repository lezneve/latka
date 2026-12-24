package app.universal.patch.manager.ui.component.patcher

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.patcher.util.ApkSizeMap
import app.universal.patch.manager.patcher.util.ApkSizeMap.Part
import kotlin.math.abs

/** The original and the patched APK side by side. [before] is null when the original is gone. */
data class ApkSizeComparison(val before: ApkSizeMap?, val after: ApkSizeMap)

@Composable
fun ApkSizeCard(comparison: ApkSizeComparison) {
    val context = LocalContext.current
    val (before, after) = comparison
    fun size(bytes: Long) = Formatter.formatShortFileSize(context, bytes)
    fun change(from: Long, to: Long) = when {
        size(abs(to - from)) == size(0) -> "="
        to > from -> "+${size(to - from)}"
        else -> "−${size(from - to)}"
    }
    val scale = maxOf(before?.total ?: 0L, after.total).coerceAtLeast(1L)

    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.apk_map_title), style = MaterialTheme.typography.titleMedium)
            before?.let { SizeBar(stringResource(R.string.apk_map_before), it, size(it.total), scale) }
            SizeBar(stringResource(R.string.apk_map_after), after, size(after.total), scale)
            Part.entries.filter { after[it] > 0 || (before?.get(it) ?: 0L) > 0 }.forEach { part ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(part.color()))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(stringResource(part.label()), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (before == null) size(after[part]) else "${size(before[part])} → ${size(after[part])}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (before != null) {
                        Text(change(before[part], after[part]), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeBar(label: String, map: ApkSizeMap, total: String, scale: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label · $total", style = MaterialTheme.typography.labelMedium)
        Row(
            Modifier
                .fillMaxWidth(map.total.toFloat() / scale)
                .height(14.dp)
                .clip(CircleShape)
        ) {
            Part.entries.filter { map[it] > 0 }.forEach { part ->
                Box(Modifier.weight(map[part].toFloat()).fillMaxHeight().background(part.color()))
            }
        }
    }
}

@Composable
private fun Part.color(): Color = when (this) {
    Part.CODE -> MaterialTheme.colorScheme.primary
    Part.NATIVE -> Color(0xFF6EA8FE)
    Part.RESOURCES -> MaterialTheme.colorScheme.error
    Part.ASSETS -> Color(0xFFE5B454)
    Part.OTHER -> MaterialTheme.colorScheme.outline
}

private fun Part.label(): Int = when (this) {
    Part.CODE -> R.string.apk_map_code
    Part.NATIVE -> R.string.apk_map_native
    Part.RESOURCES -> R.string.apk_map_resources
    Part.ASSETS -> R.string.apk_map_assets
    Part.OTHER -> R.string.apk_map_other
}
