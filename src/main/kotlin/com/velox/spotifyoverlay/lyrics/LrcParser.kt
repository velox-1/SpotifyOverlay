package com.velox.spotifyoverlay.lyrics

/**
 * Parses LRCLIB's raw `syncedLyrics` string (standard LRC format) into a
 * sorted list of [LyricLine]. Handles the common variants:
 *   [01:23.45]Some line
 *   [01:23]Some line              (no fractional seconds)
 *   [01:23.4]Some line            (1-digit fraction, i.e. tenths)
 *   [00:12.00][00:45.00]Same line (multiple timestamps sharing one line)
 */
object LrcParser {

    private val TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]""")

    fun parse(raw: String): List<LyricLine> {

        val lines = mutableListOf<LyricLine>()

        raw.lineSequence().forEach { rawLine ->

            val tags = TAG_REGEX.findAll(rawLine).toList()

            if (tags.isEmpty()) return@forEach

            val text = rawLine
                .substring(tags.last().range.last + 1)
                .trim()

            for (tag in tags) {

                val minutes = tag.groupValues[1].toLongOrNull() ?: continue
                val seconds = tag.groupValues[2].toLongOrNull() ?: continue
                val fraction = tag.groupValues[3]

                val fractionMs = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100L
                    2 -> fraction.toLong() * 10L
                    else -> fraction.toLong()
                }

                val timestampMs =
                    (minutes * 60 + seconds) * 1000 + fractionMs

                lines.add(LyricLine(timestampMs, text))
            }
        }

        return lines.sortedBy { it.timestampMs }
    }
}