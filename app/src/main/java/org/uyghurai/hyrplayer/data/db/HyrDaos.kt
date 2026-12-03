package org.uyghurai.hyrplayer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.uyghurai.hyrplayer.data.model.PlaylistEntity
import org.uyghurai.hyrplayer.data.model.PlaylistItemEntity
import org.uyghurai.hyrplayer.data.model.VaultEntryEntity
import org.uyghurai.hyrplayer.data.model.WatchHistoryEntity

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC")
    fun observeHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC")
    suspend fun getAll(): List<WatchHistoryEntity>

    @Query("SELECT * FROM watch_history WHERE mediaUri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addItem(item: PlaylistItemEntity)

    @Query("SELECT mediaUri FROM playlist_items WHERE playlistId = :playlistId ORDER BY sortOrder ASC")
    suspend fun getUrisForPlaylist(playlistId: Long): List<String>

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaUri = :uri")
    suspend fun removeItem(playlistId: Long, uri: String)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY addedAt DESC")
    fun observeVaultEntries(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries")
    suspend fun getAllEntries(): List<VaultEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: VaultEntryEntity): Long

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM vault_entries")
    suspend fun clearAll()
}
