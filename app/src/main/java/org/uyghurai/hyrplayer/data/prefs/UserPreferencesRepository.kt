package org.uyghurai.hyrplayer.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.uyghurai.hyrplayer.core.i18n.AppLanguage
import org.uyghurai.hyrplayer.core.i18n.LocaleManager
import org.uyghurai.hyrplayer.data.model.DecoderMode
import org.uyghurai.hyrplayer.data.model.ThemeMode

private val Context.dataStore by preferencesDataStore(name = "hyr_player_prefs")

data class UserSettings(
    val language: AppLanguage = AppLanguage.UYGHUR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val decoderMode: DecoderMode = DecoderMode.HW,
    val defaultSpeed: Float = 1.0f,
    val subtitleFontSizeSp: Int = 18,
    val nightModeOverlay: Boolean = false,
    val vaultPinHash: String? = null,
    val vaultFailedAttempts: Int = 0,
    val vaultLockoutUntilMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val DECODER = stringPreferencesKey("decoder_mode")
        val SPEED = floatPreferencesKey("default_speed")
        val SUBTITLE_SIZE = intPreferencesKey("subtitle_size_sp")
        val NIGHT_MODE = booleanPreferencesKey("night_mode_overlay")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_FAILED = intPreferencesKey("vault_failed_attempts")
        val VAULT_LOCKOUT = longPreferencesKey("vault_lockout_until_ms")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: LocaleManager.DEFAULT_LANGUAGE),
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            decoderMode = runCatching { DecoderMode.valueOf(prefs[Keys.DECODER] ?: "HW") }.getOrDefault(DecoderMode.HW),
            defaultSpeed = prefs[Keys.SPEED] ?: 1.0f,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_SIZE] ?: 18,
            nightModeOverlay = prefs[Keys.NIGHT_MODE] ?: false,
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH],
            vaultFailedAttempts = prefs[Keys.VAULT_FAILED] ?: 0,
            vaultLockoutUntilMs = prefs[Keys.VAULT_LOCKOUT] ?: 0L
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setDecoderMode(mode: DecoderMode) {
        context.dataStore.edit { it[Keys.DECODER] = mode.name }
    }

    suspend fun setNightModeOverlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NIGHT_MODE] = enabled }
    }

    suspend fun setSubtitleSize(sizeSp: Int) {
        context.dataStore.edit { it[Keys.SUBTITLE_SIZE] = sizeSp.coerceIn(12, 36) }
    }

    suspend fun saveVaultPinHash(hash: String) {
        context.dataStore.edit {
            it[Keys.VAULT_PIN_HASH] = hash
            it[Keys.VAULT_FAILED] = 0
            it[Keys.VAULT_LOCKOUT] = 0L
        }
    }

    suspend fun recordVaultAttempt(success: Boolean, lockoutUntilMs: Long = 0L) {
        context.dataStore.edit {
            if (success) {
                it[Keys.VAULT_FAILED] = 0
                it[Keys.VAULT_LOCKOUT] = 0L
            } else {
                it[Keys.VAULT_FAILED] = (it[Keys.VAULT_FAILED] ?: 0) + 1
                it[Keys.VAULT_LOCKOUT] = lockoutUntilMs
            }
        }
    }
}
