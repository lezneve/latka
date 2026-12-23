package app.universal.patch.manager.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.ui.component.design.TextButton
import app.universal.patch.manager.ui.theme.Theme
import app.universal.patch.manager.util.appLanguageOptions

internal enum class TopLevelThemeChoice {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

@Composable
internal fun SettingsLanguageDialog(
    selectedCode: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_language)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                appLanguageOptions.forEach { option ->
                    val selected = option.code.equals(selectedCode, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option.code) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(option.code) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(option.labelRes),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
internal fun SettingsThemeDialog(
    selected: TopLevelThemeChoice,
    onSelect: (TopLevelThemeChoice) -> Unit,
    onDismiss: () -> Unit
) {
    val choices = listOf(
        TopLevelThemeChoice.SYSTEM to R.string.system,
        TopLevelThemeChoice.LIGHT to R.string.light,
        TopLevelThemeChoice.DARK to R.string.dark,
        TopLevelThemeChoice.AMOLED to R.string.theme_preset_amoled
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_section)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                choices.forEach { (choice, labelRes) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(choice) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = choice == selected,
                            onClick = { onSelect(choice) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

internal fun resolveTopLevelThemeChoice(theme: Theme, pureBlack: Boolean): TopLevelThemeChoice =
    when {
        theme == Theme.DARK && pureBlack -> TopLevelThemeChoice.AMOLED
        theme == Theme.LIGHT -> TopLevelThemeChoice.LIGHT
        theme == Theme.DARK -> TopLevelThemeChoice.DARK
        else -> TopLevelThemeChoice.SYSTEM
    }
