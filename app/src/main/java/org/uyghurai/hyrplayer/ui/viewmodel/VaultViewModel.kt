package org.uyghurai.hyrplayer.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.uyghurai.hyrplayer.HyrPlayerApp
import org.uyghurai.hyrplayer.core.security.PathValidator
import org.uyghurai.hyrplayer.core.security.PinHashManager
import org.uyghurai.hyrplayer.data.model.VaultEntryEntity
import org.uyghurai.hyrplayer.data.model.VideoItem
import java.io.File
import java.util.UUID

data class VaultUiState(
    val isPinConfigured: Boolean = false,
    val isUnlocked: Boolean = false,
    val lockoutRemainingSec: Long = 0L,
    val entries: List<VaultEntryEntity> = emptyList(),
    val errorFlag: Boolean = false
)

class VaultViewModel(private val app: HyrPlayerApp) : ViewModel() {

    private val isUnlocked = MutableStateFlow(false)
    private val errorFlag = MutableStateFlow(false)
    private val vaultDir: File by lazy {
        File(app.filesDir, "private_vault").apply {
            if (!exists()) mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) nomedia.createNewFile()
        }
    }
    private val tempPlaybackDir: File by lazy {
        File(app.cacheDir, "vault_stream_tmp").apply { if (!exists()) mkdirs() }
    }

    val uiState: StateFlow<VaultUiState> = combine(
        app.preferences.settingsFlow,
        app.database.vaultDao().observeVaultEntries(),
        isUnlocked,
        errorFlag
    ) { settings, entries, unlocked, err ->
        val now = System.currentTimeMillis()
        val remaining = ((settings.vaultLockoutUntilMs - now) / 1000L).coerceAtLeast(0L)
        VaultUiState(
            isPinConfigured = !settings.vaultPinHash.isNullOrBlank(),
            isUnlocked = unlocked,
            lockoutRemainingSec = remaining,
            entries = if (unlocked) entries else emptyList(),
            errorFlag = err
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VaultUiState())

    fun setupPin(pin: String): Boolean {
        if (!PinHashManager.isValidPinFormat(pin)) {
            errorFlag.value = true
            return false
        }
        viewModelScope.launch {
            val hash = PinHashManager.hashPin(pin)
            app.preferences.saveVaultPinHash(hash)
            isUnlocked.value = true
            errorFlag.value = false
        }
        return true
    }

    fun unlockWithPin(pin: String) {
        viewModelScope.launch {
            val settings = app.preferences.settingsFlow.first()
            val now = System.currentTimeMillis()
            if (settings.vaultLockoutUntilMs > now) return@launch

            val stored = settings.vaultPinHash ?: return@launch
            if (PinHashManager.verifyPin(pin, stored)) {
                app.preferences.recordVaultAttempt(success = true)
                isUnlocked.value = true
                errorFlag.value = false
            } else {
                val nextAttempts = settings.vaultFailedAttempts + 1
                val lockoutSec = PinHashManager.lockoutSecondsForFailures(nextAttempts)
                val lockoutUntil = if (lockoutSec > 0) now + lockoutSec * 1000L else 0L
                app.preferences.recordVaultAttempt(success = false, lockoutUntilMs = lockoutUntil)
                errorFlag.value = true
            }
        }
    }

    fun unlockBiometricSuccess() {
        isUnlocked.value = true
        errorFlag.value = false
    }

    fun lockVault() {
        isUnlocked.value = false
        clearTempPlaybackFiles()
    }

    fun moveVideoToVault(video: VideoItem, onDone: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                val encName = "vault_${UUID.randomUUID()}.hyrv"
                val destFile = PathValidator.resolveSafeFile(vaultDir, encName)
                app.contentResolver.openInputStream(Uri.parse(video.uri))?.use { input ->
                    app.vaultCrypto.encryptStreamToFile(input, destFile)
                } ?: error("Cannot open video input stream")

                app.database.vaultDao().insert(
                    VaultEntryEntity(
                        originalFileName = PathValidator.sanitizeFileName(video.displayName),
                        encryptedFileName = encName,
                        durationMs = video.durationMs,
                        sizeBytes = video.sizeBytes
                    )
                )
                app.mediaScanner.deleteVideo(video.uri)
                true
            }.onFailure {
                app.logger.error("PrivateVault", "Failed moving video to vault", it)
            }.getOrDefault(false)

            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    suspend fun decryptForPlayback(entry: VaultEntryEntity): File? = withContext(Dispatchers.IO) {
        runCatching {
            val encFile = PathValidator.resolveSafeFile(vaultDir, entry.encryptedFileName)
            val tmpFile = PathValidator.resolveSafeFile(tempPlaybackDir, "play_${entry.id}_${entry.originalFileName}")
            app.vaultCrypto.decryptFileToFile(encFile, tmpFile)
            tmpFile
        }.onFailure {
            app.logger.error("PrivateVault", "Failed decrypting vault item", it)
        }.getOrNull()
    }

    fun deleteEntry(entry: VaultEntryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val encFile = PathValidator.resolveSafeFile(vaultDir, entry.encryptedFileName)
                app.vaultCrypto.secureDelete(encFile)
                app.database.vaultDao().deleteById(entry.id)
            }
        }
    }

    fun secureWipeAll() {
        viewModelScope.launch(Dispatchers.IO) {
            vaultDir.listFiles()?.forEach { file ->
                if (file.name != ".nomedia") app.vaultCrypto.secureDelete(file)
            }
            clearTempPlaybackFiles()
            app.database.vaultDao().clearAll()
        }
    }

    fun clearTempPlaybackFiles() {
        tempPlaybackDir.listFiles()?.forEach { app.vaultCrypto.secureDelete(it) }
    }
}
