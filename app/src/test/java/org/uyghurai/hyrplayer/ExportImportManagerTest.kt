package org.uyghurai.hyrplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.uyghurai.hyrplayer.core.export.BackupPlaylist
import org.uyghurai.hyrplayer.core.export.ExportImportManager
import org.uyghurai.hyrplayer.core.export.HyrBackupPayload

class ExportImportManagerTest {
    @Test
    fun roundTripJsonBackupPreservesPlaylistsAndLanguage() {
        val payload = HyrBackupPayload(
            exportedAtEpochMs = 1764748800000L,
            languageCode = "ug",
            playlists = listOf(BackupPlaylist("دەرسلەر", listOf("content://media/1")))
        )
        val raw = ExportImportManager.serialize(payload)
        val decoded = ExportImportManager.deserialize(raw)
        assertTrue(decoded.isSuccess)
        assertEquals("ug", decoded.getOrThrow().languageCode)
        assertEquals("دەرسلەر", decoded.getOrThrow().playlists.first().name)
    }
}
