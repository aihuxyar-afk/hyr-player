package org.uyghurai.hyrplayer.player

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleParser {
    private val SRT_TIME = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")
    private val RTL_CHAR = Regex("""[\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF]""")
    private const val RLE_MARK = "\u202B"
    private const val PDF_MARK = "\u202C"

    fun parseSrtOrVtt(rawContent: String, offsetMs: Long = 0L): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val normalized = rawContent.replace("\r\n", "\n").removePrefix("\uFEFF")
        val blocks = normalized.split(Regex("""\n{2,}"""))

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val timeLineIndex = lines.indexOfFirst { SRT_TIME.containsMatchIn(it) }
            if (timeLineIndex < 0) continue

            val match = SRT_TIME.find(lines[timeLineIndex]) ?: continue
            val start = toMs(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4]) + offsetMs
            val end = toMs(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8]) + offsetMs
            val textBody = lines.drop(timeLineIndex + 1)
                .joinToString("\n")
                .replace(Regex("""<[^>]+>"""), "")
                .trim()

            if (textBody.isNotEmpty() && end > start) {
                cues.add(
                    SubtitleCue(
                        startMs = start.coerceAtLeast(0L),
                        endMs = end.coerceAtLeast(0L),
                        text = formatForRtlIfNeeded(textBody)
                    )
                )
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun activeCueAt(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? =
        cues.firstOrNull { positionMs in it.startMs..it.endMs }

    fun formatForRtlIfNeeded(text: String): String =
        if (RTL_CHAR.containsMatchIn(text)) "$RLE_MARK$text$PDF_MARK" else text

    fun mimeTypeForExtension(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "vtt" -> "text/vtt"
        "ass", "ssa" -> "text/x-ssa"
        else -> "application/x-subrip"
    }

    private fun toMs(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()
}
