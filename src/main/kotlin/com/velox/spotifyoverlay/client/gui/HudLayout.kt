package com.velox.spotifyoverlay.client.hud

import com.velox.spotifyoverlay.client.config.HudConfig
import com.velox.spotifyoverlay.lyrics.LyricsState
import net.minecraft.client.Minecraft
import kotlin.math.max

object HudLayout {

    const val TOP_HEIGHT = 40

    const val LYRIC_TOP_PADDING = 8
    const val LYRIC_LINE_HEIGHT = 14
    const val ACTIVE_LYRIC_HEIGHT = 20  
    const val STATUS_HEIGHT = 28

    const val LYRICS_BEFORE = 2
    const val LYRICS_AFTER = 2
    const val MARGIN = 8

    const val ART_SIZE = 32
    const val ART_PADDING = 4
    const val ART_TEXT_GAP = 4  // was 6 — match ART_PADDING so both gaps are equal

    const val MIN_WIDTH = 150
    const val MAX_WIDTH_PERCENT = 0.35f

    const val TIMER_GAP = 20


    /**
     * The single source of truth for the panel's real (scaled) draw width.
     * Both the editor preview and the live HUD renderer call this, so a
     * HudConfig.scale change can never make them disagree the way anchor
     * position once did. Defaults to the user's current scale so existing
     * call sites pick it up automatically.
     */
    fun calculateWidth(scale: Float = HudConfig.scale, positionMs: Long = -1L): Int {

        val state = com.velox.spotifyoverlay.state.PlaybackState.snapshot()

        val font = Minecraft.getInstance().font

        val title =
            state.title ?: "Unknown title"

        val artist =
            state.artist ?: "Unknown artist"


        val titleWidth = font.width(title)
        val artistWidth = font.width(artist)

        val lyricWidth =
            if (LyricsState.status == LyricsState.Status.FOUND) {
                if (positionMs >= 0L) {
                    LyricsState.visibleLongestLineWidth(positionMs)
                } else {
                    LyricsState.longestLineWidth()
                }
            } else {
                0
            }

        val longestText =
            max(
                max(titleWidth, artistWidth),
                lyricWidth
            )


        var timerWidth = 0

        if (state.durationMs > 0) {

            val current =
                formatTime(state.positionMs)

            val total =
                formatTime(state.durationMs)

            timerWidth =
                font.width("$current / $total") + TIMER_GAP
        }


        val desiredUnscaled =
            ART_SIZE +
            ART_PADDING +
            ART_TEXT_GAP +
            longestText +
            16 +
            timerWidth

        val desired = (desiredUnscaled * scale).toInt()

        val minWidth = (MIN_WIDTH * scale).toInt()

        val maxWidth =
            max(
                minWidth,
                (Minecraft.getInstance()
                    .window.guiScaledWidth *
                        MAX_WIDTH_PERCENT)
                    .toInt()
            )


        return desired.coerceIn(
            minWidth,
            maxWidth
        )
    }

    /** Scaled panel height including lyric area. */
    fun calculateHeight(scale: Float = HudConfig.scale): Int {

        val extraHeight =
            when (LyricsState.status) {

                LyricsState.Status.FETCHING,
                LyricsState.Status.NONE -> {
                    STATUS_HEIGHT
                }

                LyricsState.Status.FOUND -> {
                    (LYRICS_BEFORE * LYRIC_LINE_HEIGHT) +
                    ACTIVE_LYRIC_HEIGHT +
                    (LYRICS_AFTER * LYRIC_LINE_HEIGHT)
                }
            }

        return ((TOP_HEIGHT + LYRIC_TOP_PADDING + extraHeight) * scale).toInt()
    }

    fun scaledArtSize(scale: Float = HudConfig.scale): Int =
        (ART_SIZE * scale).toInt()

    fun scaledArtPadding(scale: Float = HudConfig.scale): Int =
        (ART_PADDING * scale).toInt()

    fun scaledTimerGap(scale: Float = HudConfig.scale): Int =
        (TIMER_GAP * scale).toInt()


    private fun formatTime(ms: Long): String {

        val seconds = ms / 1000

        val minutes = seconds / 60

        val remaining =
            seconds % 60

        return "%d:%02d"
            .format(minutes, remaining)
    }
}