package org.uyghurai.hyrplayer.core.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class HyrBackupPayload(
    val schemaVersion: Int = 1,
    val app: String = "HYR Player",
    val group: String = "UyghurAI",
    val exportedAtEpochMs: Long,
    val languageCode: String = "ug",
    val themeMode: String = "SYSTEM",
    val decoderMode: String = "HW",
    val playlists: List<BackupPlaylist> = emptyList(),
    val watchHistory: List<BackupHistoryEntry> = emptyList()
)

@Serializable
data class BackupPlaylist(
    val name: String,
    val videoUris: List<String>
)

@Serializable
data class BackupHistoryEntry(
    val mediaUri: String,
    val title: String,
    val lastPositionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

object ExportImportManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun serialize(payload: HyrBackupPayload): String = json.encodeToString(payload)

    fun deserialize(rawJson: String): Result<HyrBackupPayload> = runCatching {
        val parsed = json.decodeFromString<HyrBackupPayload>(rawJson)
        require(parsed.schemaVersion == 1) { "Unsupported backup schema version" }
        require(parsed.app == "HYR Player") { "Invalid backup source" }
        parsed
    }
}
