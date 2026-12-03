package org.uyghurai.hyrplayer.data.repository

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.uyghurai.hyrplayer.core.logging.LocalLogger
import org.uyghurai.hyrplayer.core.security.PathValidator
import org.uyghurai.hyrplayer.data.model.VideoFolder
import org.uyghurai.hyrplayer.data.model.VideoItem

class MediaScannerRepository(
    private val context: Context,
    private val logger: LocalLogger
) {
    suspend fun scanAllVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<VideoItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.RELATIVE_PATH
            } else {
                MediaStore.Video.Media.DATA
            }
        )

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val pathCol = cursor.getColumnIndex(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Video.Media.RELATIVE_PATH
                    } else {
                        MediaStore.Video.Media.DATA
                    }
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val displayName = cursor.getString(nameCol) ?: "video_$id"
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName
                    val folderName = cursor.getString(bucketCol) ?: "Internal"
                    val folderPath = if (pathCol >= 0) cursor.getString(pathCol) ?: folderName else folderName

                    results.add(
                        VideoItem(
                            id = id,
                            uri = contentUri.toString(),
                            title = title,
                            displayName = displayName,
                            folderName = folderName,
                            folderPath = folderPath,
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            dateAddedSec = cursor.getLong(dateCol),
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            mimeType = cursor.getString(mimeCol) ?: "video/*"
                        )
                    )
                }
            }
        }.onFailure {
            logger.error("MediaScanner", "Failed scanning videos", it)
        }
        results
    }

    fun groupByFolder(videos: List<VideoItem>): List<VideoFolder> =
        videos.groupBy { it.folderName }
            .map { (name, items) ->
                VideoFolder(
                    name = name,
                    path = items.firstOrNull()?.folderPath ?: name,
                    videoCount = items.size,
                    totalSizeBytes = items.sumOf { it.sizeBytes }
                )
            }
            .sortedBy { it.name.lowercase() }

    suspend fun renameVideo(uriString: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = PathValidator.sanitizeFileName(newName)
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, safeName)
            }
            context.contentResolver.update(Uri.parse(uriString), values, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun deleteVideo(uriString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.delete(Uri.parse(uriString), null, null) > 0
        }.getOrDefault(false)
    }

    fun buildShareIntent(video: VideoItem): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = video.mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(video.uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}
