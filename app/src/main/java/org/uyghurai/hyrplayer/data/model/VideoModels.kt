package org.uyghurai.hyrplayer.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

data class VideoItem(
    val id: Long,
    val uri: String,
    val title: String,
    val displayName: String,
    val folderName: String,
    val folderPath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val lastPositionMs: Long = 0L
) {
    val is4k: Boolean get() = width >= 3840 || height >= 2160
    val isHd: Boolean get() = width >= 1280 || height >= 720
    val resolutionLabel: String
        get() = when {
            is4k -> "4K"
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height > 0 -> "${height}p"
            else -> "SD"
        }
}

data class VideoFolder(
    val name: String,
    val path: String,
    val videoCount: Int,
    val totalSizeBytes: Long
)

enum class SortOrder { NAME, DATE, SIZE, DURATION }
enum class DecoderMode { HW, HW_PLUS, SW }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AspectRatioMode { FIT, FILL, STRETCH, RATIO_16_9, RATIO_4_3, ORIGINAL }

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val mediaUri: String,
    val title: String,
    val lastPositionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaUri"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaUri: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalFileName: String,
    val encryptedFileName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val addedAt: Long = System.currentTimeMillis()
)
