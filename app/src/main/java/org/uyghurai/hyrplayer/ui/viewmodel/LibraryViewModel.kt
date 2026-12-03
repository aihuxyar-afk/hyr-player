package org.uyghurai.hyrplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.uyghurai.hyrplayer.HyrPlayerApp
import org.uyghurai.hyrplayer.core.export.BackupHistoryEntry
import org.uyghurai.hyrplayer.core.export.BackupPlaylist
import org.uyghurai.hyrplayer.core.export.ExportImportManager
import org.uyghurai.hyrplayer.core.export.HyrBackupPayload
import org.uyghurai.hyrplayer.core.i18n.AppLanguage
import org.uyghurai.hyrplayer.data.model.DecoderMode
import org.uyghurai.hyrplayer.data.model.PlaylistEntity
import org.uyghurai.hyrplayer.data.model.PlaylistItemEntity
import org.uyghurai.hyrplayer.data.model.SortOrder
import org.uyghurai.hyrplayer.data.model.ThemeMode
import org.uyghurai.hyrplayer.data.model.VideoFolder
import org.uyghurai.hyrplayer.data.model.VideoItem
import org.uyghurai.hyrplayer.data.model.WatchHistoryEntity

data class LibraryUiState(
    val allVideos: List<VideoItem> = emptyList(),
    val filteredVideos: List<VideoItem> = emptyList(),
    val folders: List<VideoFolder> = emptyList(),
    val recentVideos: List<WatchHistoryEntity> = emptyList(),
    val playlists: List<PlaylistEntity> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.DATE,
    val selectedFolder: String? = null,
    val isScanning: Boolean = false
)

class LibraryViewModel(private val app: HyrPlayerApp) : ViewModel() {

    private val rawVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.DATE)
    private val selectedFolder = MutableStateFlow<String?>(null)
    private val isScanning = MutableStateFlow(false)

    val uiState: StateFlow<LibraryUiState> = combine(
        rawVideos,
        searchQuery,
        sortOrder,
        selectedFolder,
        app.database.watchHistoryDao().observeHistory(),
        app.database.playlistDao().observePlaylists(),
        isScanning
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val videos = values[0] as List<VideoItem>
        val query = values[1] as String
        val sort = values[2] as SortOrder
        val folder = values[3] as String?
        @Suppress("UNCHECKED_CAST")
        val history = values[4] as List<WatchHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val playlists = values[5] as List<PlaylistEntity>
        val scanning = values[6] as Boolean

        val historyMap = history.associateBy { it.mediaUri }
        val enriched = videos.map { v ->
            v.copy(lastPositionMs = historyMap[v.uri]?.lastPositionMs ?: 0L)
        }

        val filtered = enriched
            .filter { folder == null || it.folderName == folder }
            .filter { query.isBlank() || it.title.contains(query, ignoreCase = true) || it.folderName.contains(query, ignoreCase = true) }
            .let { list ->
                when (sort) {
                    SortOrder.NAME -> list.sortedBy { it.title.lowercase() }
                    SortOrder.DATE -> list.sortedByDescending { it.dateAddedSec }
                    SortOrder.SIZE -> list.sortedByDescending { it.sizeBytes }
                    SortOrder.DURATION -> list.sortedByDescending { it.durationMs }
                }
            }

        LibraryUiState(
            allVideos = enriched,
            filteredVideos = filtered,
            folders = app.mediaScanner.groupByFolder(enriched),
            recentVideos = history.take(10),
            playlists = playlists,
            searchQuery = query,
            sortOrder = sort,
            selectedFolder = folder,
            isScanning = scanning
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun scanLibrary() {
        viewModelScope.launch {
            isScanning.value = true
            rawVideos.value = app.mediaScanner.scanAllVideos()
            isScanning.value = false
        }
    }

    fun updateSearch(query: String) { searchQuery.value = query }
    fun updateSort(order: SortOrder) { sortOrder.value = order }
    fun selectFolder(folderName: String?) { selectedFolder.value = folderName }

    fun renameVideo(uri: String, newName: String) {
        viewModelScope.launch {
            if (app.mediaScanner.renameVideo(uri, newName)) scanLibrary()
        }
    }

    fun deleteVideo(uri: String) {
        viewModelScope.launch {
            if (app.mediaScanner.deleteVideo(uri)) scanLibrary()
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            app.database.playlistDao().insertPlaylist(PlaylistEntity(name = name.trim()))
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            app.database.playlistDao().deletePlaylist(id)
        }
    }

    fun addVideoToPlaylist(playlistId: Long, videoUri: String) {
        viewModelScope.launch {
            app.database.playlistDao().addItem(PlaylistItemEntity(playlistId = playlistId, mediaUri = videoUri))
        }
    }

    suspend fun exportBackupJson(): String {
        val settings = app.preferences.settingsFlow.first()
        val playlists = app.database.playlistDao().getAllPlaylists().map { pl ->
            BackupPlaylist(pl.name, app.database.playlistDao().getUrisForPlaylist(pl.id))
        }
        val history = app.database.watchHistoryDao().getAll().map {
            BackupHistoryEntry(it.mediaUri, it.title, it.lastPositionMs, it.durationMs, it.updatedAt)
        }
        val payload = HyrBackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            languageCode = settings.language.code,
            themeMode = settings.themeMode.name,
            decoderMode = settings.decoderMode.name,
            playlists = playlists,
            watchHistory = history
        )
        return ExportImportManager.serialize(payload)
    }

    suspend fun importBackupJson(rawJson: String): Boolean {
        val parsed = ExportImportManager.deserialize(rawJson).getOrElse {
            app.logger.error("ExportImport", "Backup parse failed", it)
            return false
        }
        app.preferences.setLanguage(AppLanguage.fromCode(parsed.languageCode))
        runCatching { ThemeMode.valueOf(parsed.themeMode) }.onSuccess { app.preferences.setThemeMode(it) }
        runCatching { DecoderMode.valueOf(parsed.decoderMode) }.onSuccess { app.preferences.setDecoderMode(it) }

        parsed.playlists.forEach { pl ->
            val id = app.database.playlistDao().insertPlaylist(PlaylistEntity(name = pl.name))
            pl.videoUris.forEachIndexed { idx, uri ->
                app.database.playlistDao().addItem(PlaylistItemEntity(id, uri, idx))
            }
        }
        parsed.watchHistory.forEach { h ->
            app.database.watchHistoryDao().upsert(
                WatchHistoryEntity(h.mediaUri, h.title, h.lastPositionMs, h.durationMs, h.updatedAt)
            )
        }
        return true
    }
}
