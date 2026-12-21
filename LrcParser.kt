package com.teguh.cardash.mode_hu.lyrics

data class LrcLine(val timeMs: Long, val text: String)

object LrcParser {
    private val lineRegex = Regex("\\[(\\d{2}):(\\d{2})(?:\\.(\\d{2,3}))?]\\s*(.*)")

    fun parse(rawLrc: String?): List<LrcLine> {
        if (rawLrc.isNullOrBlank()) return emptyList()
        return rawLrc.lines()
            .mapNotNull { line ->
                val match = lineRegex.find(line.trim()) ?: return@mapNotNull null
                val min = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val sec = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val fracStr = match.groupValues[3]
                val ms = when (fracStr.length) {
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    3 -> fracStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isEmpty()) null else LrcLine(min * 60_000L + sec * 1_000L + ms, text)
            }
            .sortedBy { it.timeMs }
    }

    fun activeIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var idx = 0
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) idx = i else break
        }
        return idx
    }
}
