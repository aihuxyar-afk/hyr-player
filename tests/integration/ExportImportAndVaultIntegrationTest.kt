package org.uyghurai.hyrplayer.tests.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.uyghurai.hyrplayer.core.export.BackupHistoryEntry
import org.uyghurai.hyrplayer.core.export.ExportImportManager
import org.uyghurai.hyrplayer.core.export.HyrBackupPayload
import org.uyghurai.hyrplayer.core.security.PinHashManager

/**
 * Integration test verifying Data Sovereignty (Export/Import) + Vault PIN security pipeline.
 */
class ExportImportAndVaultIntegrationTest {
    @Test
    fun backupExportNeverContainsVaultPinHash() {
        val pinHash = PinHashManager.hashPin("987654")
        val backup = HyrBackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            watchHistory = listOf(BackupHistoryEntry("content://v/1", "Demo", 5000L, 60000L, 1L))
        )
        val json = ExportImportManager.serialize(backup)
        assertTrue(!json.contains(pinHash))
        assertEquals("HYR Player", ExportImportManager.deserialize(json).getOrThrow().app)
    }
}
