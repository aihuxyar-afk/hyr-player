package org.uyghurai.hyrplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.uyghurai.hyrplayer.R
import org.uyghurai.hyrplayer.data.model.VaultEntryEntity
import org.uyghurai.hyrplayer.ui.viewmodel.VaultUiState

@Composable
fun PrivateVaultScreen(
    uiState: VaultUiState,
    onSetupPin: (String) -> Unit,
    onVerifyPin: (String) -> Unit,
    onLock: () -> Unit,
    onPlayEntry: (VaultEntryEntity) -> Unit,
    onDeleteEntry: (VaultEntryEntity) -> Unit,
    onSecureWipeAll: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }

    if (!uiState.isUnlocked) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(R.string.vault_title), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (uiState.isPinConfigured) stringResource(R.string.vault_enter_pin) else stringResource(R.string.vault_setup_pin),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true
            )
            if (uiState.lockoutRemainingSec > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.vault_locked_out, uiState.lockoutRemainingSec),
                    color = MaterialTheme.colorScheme.error
                )
            } else if (uiState.errorFlag) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(R.string.vault_pin_wrong), color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                enabled = pinInput.length >= 4 && uiState.lockoutRemainingSec == 0L,
                onClick = {
                    if (uiState.isPinConfigured) onVerifyPin(pinInput) else onSetupPin(pinInput)
                    pinInput = ""
                }
            ) {
                Text(stringResource(R.string.confirm))
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Text(stringResource(R.string.vault_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSecureWipeAll) { Text(stringResource(R.string.vault_secure_wipe)) }
                IconButton(onClick = onLock) { Icon(Icons.Default.LockOpen, contentDescription = null) }
            }
        }
        if (uiState.entries.isEmpty()) {
            Text(stringResource(R.string.vault_empty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.entries, key = { it.id }) { entry ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayEntry(entry) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.originalFileName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${formatDuration(entry.durationMs)} • ${formatSize(entry.sizeBytes)} • AES-256-GCM",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(onClick = { onDeleteEntry(entry) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                            }
                        }
                    }
                }
            }
        }
    }
}
