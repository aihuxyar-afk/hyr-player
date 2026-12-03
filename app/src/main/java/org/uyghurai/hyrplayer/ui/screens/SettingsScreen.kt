package org.uyghurai.hyrplayer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.uyghurai.hyrplayer.R
import org.uyghurai.hyrplayer.core.i18n.AppLanguage
import org.uyghurai.hyrplayer.data.model.DecoderMode
import org.uyghurai.hyrplayer.data.model.ThemeMode
import org.uyghurai.hyrplayer.data.prefs.UserSettings
import org.uyghurai.hyrplayer.ui.components.UyghurAiAboutDialog
import org.uyghurai.hyrplayer.ui.components.UyghurAiFooter

@Composable
fun SettingsScreen(
    settings: UserSettings,
    recentLogs: List<String>,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onDecoderSelected: (DecoderMode) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    var showAbout by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        // Language Selector (Uyghur Default, Arabic, English)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.language == AppLanguage.UYGHUR,
                        onClick = { onLanguageSelected(AppLanguage.UYGHUR) },
                        label = { Text(stringResource(R.string.lang_ug)) }
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ARABIC,
                        onClick = { onLanguageSelected(AppLanguage.ARABIC) },
                        label = { Text(stringResource(R.string.lang_ar)) }
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                        label = { Text(stringResource(R.string.lang_en)) }
                    )
                }
            }
        }

        // Appearance (Unified UyghurAI Light/Dark)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeSelected(ThemeMode.SYSTEM) },
                        label = { Text(stringResource(R.string.theme_system)) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeSelected(ThemeMode.LIGHT) },
                        label = { Text(stringResource(R.string.theme_light)) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeSelected(ThemeMode.DARK) },
                        label = { Text(stringResource(R.string.theme_dark)) }
                    )
                }
            }
        }

        // Hardware / Software Decoder
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_decoder), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecoderMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.decoderMode == mode,
                            onClick = { onDecoderSelected(mode) },
                            label = { Text(mode.name.replace("_", "+")) }
                        )
                    }
                }
            }
        }

        // Data Sovereignty (Export / Import JSON)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_data_sovereignty), style = MaterialTheme.typography.titleMedium)
                Button(onClick = onExportJson, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_export_json))
                }
                OutlinedButton(onClick = onImportJson, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_import_json))
                }
                OutlinedButton(onClick = { showLogs = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_view_logs))
                }
            }
        }

        OutlinedButton(onClick = { showAbout = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_about))
        }

        Spacer(modifier = Modifier.height(8.dp))
        UyghurAiFooter()
    }

    if (showAbout) {
        UyghurAiAboutDialog(onDismiss = { showAbout = false })
    }

    if (showLogs) {
        AlertDialog(
            onDismissRequest = { showLogs = false },
            title = { Text(stringResource(R.string.settings_view_logs)) },
            text = {
                Text(
                    text = if (recentLogs.isEmpty()) "logs/hyr_player.jsonl (empty)" else recentLogs.joinToString("\n"),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showLogs = false }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}
