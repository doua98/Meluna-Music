package com.example.data.remote

import com.example.data.model.LyricLine

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    fun parseSynced(rawLrc: String): List<LyricLine> {
        val parsed = mutableListOf<LyricLine>()
        rawLrc.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val match = lineRegex.matchEntire(trimmed) ?: return@forEach
            val minutes = match.groupValues[1].toLongOrNull() ?: 0L
            val seconds = match.groupValues[2].toLongOrNull() ?: 0L
            val fractionRaw = match.groupValues[3]
            val fractionMs = when (fractionRaw.length) {
                0 -> 0L
                1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                else -> (fractionRaw.take(3).toLongOrNull() ?: 0L)
            }
            val lyricText = match.groupValues[4].trim()
            if (lyricText.isNotEmpty()) {
                val timeMs = (minutes * 60_000L) + (seconds * 1_000L) + fractionMs
                parsed.add(LyricLine(timeMs = timeMs, text = lyricText))
            }
        }
        return parsed.sortedBy { it.timeMs }
    }

    fun parsePlain(rawPlain: String): List<LyricLine> {
        return rawPlain.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { index, text ->
                LyricLine(timeMs = index * 3_500L, text = text)
            }
            .toList()
    }
}
