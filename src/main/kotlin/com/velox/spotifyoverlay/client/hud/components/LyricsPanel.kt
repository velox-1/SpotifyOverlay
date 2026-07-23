package com.velox.spotifyoverlay.client.hud.components

import kotlin.math.abs

import com.velox.spotifyoverlay.anim.MarqueeText as MarqueeState
import com.velox.spotifyoverlay.anim.LyricScrollAnimator
import com.velox.spotifyoverlay.client.hud.Colors
import com.velox.spotifyoverlay.client.hud.HudLayout
import com.velox.spotifyoverlay.lyrics.LyricsState
import com.velox.spotifyoverlay.lyrics.ProfanityFilter
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor

object LyricsPanel {

    private val activeLyricMarquee = MarqueeState()

    private val scrollAnimator = LyricScrollAnimator()

    private var previousIndex = -1

    // Opacity tiers matching the original mockup: "Very Low", "Low", "Pure White",
    // "Low", "Very Low" for offsets -2..+2. Symmetric since the window is now
    // symmetric (2 before / 2 after).
    private const val VERY_LOW_OPACITY = 0x40FFFFFF
    private const val LOW_OPACITY = 0x80FFFFFF.toInt()
    private const val FULL_OPACITY = 0xFFFFFFFF.toInt()

    // Slight size bump on the active line for the "Large, Bold" emphasis the
    // mockup called for. Not true bold (vanilla text doesn't expose that here
    // without a Style/Component wrapper), but the size difference alone reads
    // clearly against the smaller, dimmer surrounding lines.
    private const val ACTIVE_LINE_SCALE = 1.15f

    /**
     * Renders the 2-before/active/2-after lyric window, centered horizontally
     * on [centerX]. [topY] is the top of the space HudLayout reserved for this
     * (i.e. y + topHeight in the caller). Slot spacing is derived from
     * HudLayout's own constants so this can never silently drift out of sync
     * with the height HudLayout reserves for it.
     */
    fun render(
        graphics: GuiGraphicsExtractor,
        centerX: Int,
        topY: Int,
        panelWidth: Int,
        positionMs: Long,
        hudScale: Float,
        alpha: Float
    ) {

        val font = Minecraft.getInstance().font

        fun s(px: Int) = (px * hudScale).toInt()

        val lyricPadding = s(16)
        val availableWidth = panelWidth - lyricPadding

        fun fitScale(text: String, baseScale: Float): Float {

            val textWidth = font.width(text) * baseScale

            return if (textWidth > availableWidth) {
                baseScale * (availableWidth / textWidth)
            } else {
                baseScale
            }
        }

        val lineHeight = s(HudLayout.LYRIC_LINE_HEIGHT)
        val activeHeight = s(HudLayout.ACTIVE_LYRIC_HEIGHT)

        val currentIndex =
            LyricsState.currentLineIndex(positionMs)

        if (currentIndex != previousIndex) {
            previousIndex = currentIndex
        }

        val scrollProgress =
            scrollAnimator.update(currentIndex)

        // Slot y-positions, top to bottom: -2, -1, active, +1, +2.
        val activeGap = (activeHeight - lineHeight) / 2

        val slotY = intArrayOf(
            topY,
            topY + lineHeight,
            topY + lineHeight * 2 + activeGap,
            topY + lineHeight * 2 + activeHeight,
            topY + lineHeight * 2 + activeHeight + lineHeight
        )

        val scissorLeft = centerX - panelWidth / 2
        val scissorRight = centerX + panelWidth / 2
        val scissorTop = topY
        val scissorBottom = slotY[4] + lineHeight

        graphics.enableScissor(scissorLeft, scissorTop, scissorRight, scissorBottom)

        val offsets = intArrayOf(-2, -1, 0, 1, 2)

        val opacities = intArrayOf(
            VERY_LOW_OPACITY,
            LOW_OPACITY,
            FULL_OPACITY,
            LOW_OPACITY,
            VERY_LOW_OPACITY
        )

        for (i in offsets.indices) {

            val offset = offsets[i]

            val oldText =
                LyricsState.lineAtIndex(
                    currentIndex - 1 + offset
                )?.let { ProfanityFilter.apply(it) }

            val newText =
                LyricsState.lineAtIndex(
                    currentIndex + offset
                )?.let { ProfanityFilter.apply(it) }

            val movement =
                lineHeight * (1f - scrollProgress)

            val oldY =
                slotY[i] - (lineHeight * scrollProgress)

            val newY =
                slotY[i] + (lineHeight * (1f - scrollProgress))

            val newScale =
                hudScale *
                (
                    1f +
                    (ACTIVE_LINE_SCALE - 1f) *
                    if (offset == 0) scrollProgress else 0f
                )

            val oldScale =
                hudScale *
                (
                    1f +
                    (ACTIVE_LINE_SCALE - 1f) *
                    if (offset == -1) (1f - scrollProgress) else 0f
                )

            // Fade resolves in the first 30% of the animation; movement
            // (via `y`, which still uses the full scrollProgress) keeps
            // gliding for the full duration. This keeps the crossfade
            // from being the visible part of the transition.
            val rawFade =
                (scrollProgress / 0.2f).coerceIn(0f, 1f)

            val fadeCurve =
                1f - (1f - rawFade) * (1f - rawFade)

            val oldFade = 1f - fadeCurve
            val newFade = 0.85f + fadeCurve * 0.15f

            if (oldText != null && oldFade > 0f) {

                drawCentered(
                    graphics,
                    font,
                    oldText,
                    centerX,
                    oldY,
                    fitScale(oldText, oldScale),
                    Colors.withAlpha(
                        opacities[i],
                        alpha * oldFade
                    )
                )
            }

            if (newText != null) {

                drawCentered(
                    graphics,
                    font,
                    newText,
                    centerX,
                    newY,
                    fitScale(newText, newScale),
                    Colors.withAlpha(
                        opacities[i],
                        alpha * newFade
                    )
                )
            }
        }

        graphics.disableScissor()
    }


    private fun drawCentered(
        graphics: GuiGraphicsExtractor,
        font: net.minecraft.client.gui.Font,
        text: String,
        centerX: Int,
        y: Float,
        scale: Float,
        color: Int
    ) {

        val textWidth = font.width(text)
        val drawX = centerX - (textWidth * scale).toInt() / 2

        val pose = graphics.pose()
        pose.pushMatrix()
        pose.translate(drawX.toFloat(), y)
        pose.scale(scale, scale)
        graphics.text(
            font,
            text,
            0,
            0,
            color,
            false
        )
        pose.popMatrix()
    }
}