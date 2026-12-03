package org.uyghurai.hyrplayer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.uyghurai.hyrplayer.core.logging.LocalLogger

class LocalLoggerTest {
    @Test
    fun redactsStoragePathsAndPins() {
        val raw = "Failed opening /storage/emulated/0/Movies/secret.mp4 with pin=123456"
        val safe = LocalLogger.redactSensitive(raw)
        assertFalse(safe.contains("/storage/emulated"))
        assertFalse(safe.contains("123456"))
        assertTrue(safe.contains("[REDACTED_PATH]"))
        assertTrue(safe.contains("pin=[REDACTED]"))
    }
}
