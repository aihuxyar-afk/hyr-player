package org.uyghurai.hyrplayer.core.security

import java.io.File

object PathValidator {
    private val ILLEGAL_CHARS = Regex("""[\\/:*?"<>|\u0000]""")

    fun sanitizeFileName(rawName: String): String {
        val stripped = rawName.trim()
            .replace("..", "_")
            .replace(ILLEGAL_CHARS, "_")
            .take(180)
        return stripped.ifBlank { "hyr_media_${System.currentTimeMillis()}" }
    }

    fun isSafeChildFile(parentDir: File, candidate: File): Boolean {
        return runCatching {
            val parentCanonical = parentDir.canonicalFile
            val candidateCanonical = candidate.canonicalFile
            candidateCanonical.path.startsWith(parentCanonical.path + File.separator)
        }.getOrDefault(false)
    }

    fun resolveSafeFile(parentDir: File, fileName: String): File {
        val safeName = sanitizeFileName(fileName)
        val target = File(parentDir, safeName)
        require(isSafeChildFile(parentDir, target)) {
            "Unsafe path resolution rejected"
        }
        return target
    }
}
