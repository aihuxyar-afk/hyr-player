package org.uyghurai.hyrplayer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import org.uyghurai.hyrplayer.data.model.PlaylistEntity
import org.uyghurai.hyrplayer.data.model.PlaylistItemEntity
import org.uyghurai.hyrplayer.data.model.VaultEntryEntity
import org.uyghurai.hyrplayer.data.model.WatchHistoryEntity

@Database(
    entities = [
        WatchHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        VaultEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HyrDatabase : RoomDatabase() {
    abstract fun watchHistoryDao(): WatchHistoryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile
        private var instance: HyrDatabase? = null

        fun getInstance(context: Context): HyrDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HyrDatabase::class.java,
                    "hyr_player.db"
                ).build().also { instance = it }
            }
    }
}
