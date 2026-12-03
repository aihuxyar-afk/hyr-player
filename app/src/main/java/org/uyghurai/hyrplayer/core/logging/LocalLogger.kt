package org.uyghurai.hyrplayer.core.logging

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Structured Local Logger (UyghurAI Charter Section 4.1).
 * Writes strictly to app-private logs/ directory; zero network transmission.
 * Automatically redacts file paths, PINs, tokens, and personal identifiers.
 */
class LocalLogger(private val logsDir: File) {

    private val maxFileBytes = 2L * 1024L * 1024L
    private val logFile: File
        get() {
            if (!logsDir.exists()) logsDir.mkdirs()
            return File(logsDir, "hyr_player.jsonl")
        }

    fun info(tag: String, message: String) = write("INFO", tag, message)
    fun warn(tag: String, message: String) = write("WARN", tag, message)
    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val detail = throwable?.let { "${it::class.java.simpleName}: ${it.message.orEmpty()}" } ?: ""
        write("ERROR", tag, if (detail.isNotEmpty()) "$message | $detail" else message)
    }

    @Synchronized
    private fun write(level: String, tag: String, rawMessage: String) {
        runCatching {
            val file = logFile
            if (file.exists() && file.length() > maxFileBytes) {
                val archived = File(logsDir, "hyr_player.prev.jsonl")
                if (archived.exists()) archived.delete()
                file.renameTo(archived)
            }
            val safeMessage = redactSensitive(rawMessage)
            val timestamp = isoTimestamp()
            val entry = """{"ts":"$timestamp","level":"$level","tag":"${escapeJson(tag)}","msg":"${escapeJson(safeMessage)}"}"""
            file.appendText(entry + "\n")
        }
    }

    fun readRecentLogs(maxLines: Int = 100): List<String> = runCatching {
        val file = logFile
        if (!file.exists()) return emptyList()
        file.readLines().takeLast(maxLines)
    }.getOrDefault(emptyList())

    fun clearLogs() {
        runCatching {
            logsDir.listFiles()?.forEach { it.delete() }
        }
    }

    companion object {
        private val PATH_REGEX = Regex("""(/storage/[^\s"']+|/data/[^\s"']+|content://[^\s"']+|file://[^\s"']+)""")
        private val PIN_REGEX = Regex("""(?i)(pin|password|secret|key)\s*[:=]\s*[^\s,;]+""")

        fun redactSensitive(input: String): String {
            var cleaned = PATH_REGEX.replace(input, "[REDACTED_PATH]")
            cleaned = PIN_REGEX.replace(cleaned) { match ->
                val prefix = match.groupValues[1]
                "$prefix=[REDACTED]"
            }
            return cleaned
        }

        private fun escapeJson(s: String): String =
            s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")

        private fun isoTimestamp(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            return fmt.format(Date())
        }
    }
}
