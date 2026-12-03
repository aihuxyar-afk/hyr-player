package org.uyghurai.hyrplayer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.uyghurai.hyrplayer.core.security.PathValidator
import java.io.File
import java.nio.file.Files

class PathValidatorTest {
    @Test
    fun sanitizeBlocksTraversalAndIllegalCharacters() {
        val cleaned = PathValidator.sanitizeFileName("../../etc/passwd:evil*.mp4")
        assertFalse(cleaned.contains(".."))
        assertFalse(cleaned.contains("/"))
        assertFalse(cleaned.contains(":"))
    }

    @Test
    fun isSafeChildFileRejectsParentEscape() {
        val parent = Files.createTempDirectory("hyr_safe").toFile()
        val outside = File(parent, "../escape.mp4")
        val inside = File(parent, "video.mp4")
        assertFalse(PathValidator.isSafeChildFile(parent, outside))
        assertTrue(PathValidator.isSafeChildFile(parent, inside))
        parent.deleteRecursively()
    }
}
