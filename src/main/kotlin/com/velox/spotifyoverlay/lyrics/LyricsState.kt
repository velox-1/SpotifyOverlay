package com.velox.spotifyoverlay.lyrics

import net.minecraft.client.Minecraft

object LyricsState {

    private const val LYRIC_LEAD_MS = 500L

    enum class Status {
        FETCHING,
        FOUND,
        NONE
    }

    private var lines: List<LyricLine> = emptyList()

    var status: Status = Status.NONE
        private set


    fun setFetching() {
        status = Status.FETCHING
    }


    fun update(
        newLines: List<LyricLine>
    ) {
        lines = newLines

        status =
            if (newLines.isEmpty())
                Status.NONE
            else
                Status.FOUND
    }


    fun clear() {
        lines = emptyList()
        status = Status.NONE
    }

    fun longestLineWidth(): Int {

        if (lines.isEmpty()) {
            return 0
        }

        val font = Minecraft.getInstance().font

        return lines.maxOf {
            font.width(it.text)
        }
    }


    /**
     * Widest rendered width among the up-to-5 lines currently visible in the
     * lyric panel (2 before, active, 2 after), centered on whichever line is
     * active at [positionMs]. Used to size the HUD panel to the lines the
     * user can actually see right now, rather than the longest line in the
     * whole song.
     */
    fun visibleLongestLineWidth(positionMs: Long): Int {

        val currentIndex = index(positionMs)

        if (currentIndex < 0)
            return 0

        val font = Minecraft.getInstance().font

        var widest = 0

        for (offset in -2..2) {

            val target = currentIndex + offset

            if (target !in lines.indices)
                continue

            val width = font.width(lines[target].text)

            if (width > widest) {
                widest = width
            }
        }

        return widest
    }

    /**
     * Text of the lyric line [offset] slots away from the currently active line
     * (0 = active, negative = earlier lines, positive = upcoming lines), or null
     * if that slot doesn't exist yet — either because playback hasn't reached
     * any line yet, or because we're near the start/end of the song and that
     * slot has nothing to show. LyricsPanel treats null as "draw nothing here",
     * which is what gives the "active line starts centered, blank space above
     * it fills in as the song plays" behavior without any special-casing.
     */

    private fun index(positionMs: Long): Int {

        if (lines.isEmpty())
            return -1

        var result = -1

        for (i in lines.indices) {

            val lineTime =
                lines[i].timestampMs - LYRIC_LEAD_MS

            if (positionMs >= lineTime) {
                result = i
            } else {
                break
            }
        }

        return result
    }


    fun lineAt(
        positionMs: Long,
        offset: Int
    ): String? {

        val index = index(positionMs)

        if (index < 0)
            return null

        val target = index + offset

        if (target !in lines.indices)
            return null

        return lines[target].text
    }

    fun lineAtIndex(index: Int): String? {

        if (index !in lines.indices)
            return null

        return lines[index].text
    }

    fun currentLineIndex(positionMs: Long): Int {
        return index(positionMs)
    }

    fun currentLineProgress(positionMs: Long): Float {

        val index =
            currentLineIndex(positionMs)

        val current =
            lines.getOrNull(index)
                ?: return 0f

        val next =
            lines.getOrNull(index + 1)
                ?: return 0f


        val duration =
            next.timestampMs - current.timestampMs


        if (duration <= 0)
            return 0f


        return (
            positionMs - current.timestampMs
        ).toFloat()
            .div(duration)
            .coerceIn(0f, 1f)
    }
}