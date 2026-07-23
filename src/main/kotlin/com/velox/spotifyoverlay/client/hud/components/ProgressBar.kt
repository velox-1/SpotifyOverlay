package com.velox.spotifyoverlay.client.hud.components

import com.velox.spotifyoverlay.client.hud.Colors
import net.minecraft.client.gui.GuiGraphicsExtractor

/**
 * Renders the thin progress line under the track info.
 *
 * The track is only ~200px wide but represents minutes of playback, so a naive
 * integer pixel fill only visibly moves once every second or so. To avoid that
 * stepped look, the leading edge pixel is blended in proportional to the
 * sub-pixel fraction of progress, so it fades in smoothly instead of snapping
 * on all at once.
 */
object ProgressBar {
    fun render(
        graphics: GuiGraphicsExtractor,
        x1: Int,
        x2: Int,
        y: Int,
        height: Int,
        progress: Float,
        alpha: Float,
    ) {
        graphics.fill(x1, y, x2, y + height, Colors.withAlpha(0x40FFFFFF, alpha))

        val trackWidth = (x2 - x1).toFloat()
        val exactFillX = x1 + trackWidth * progress.coerceIn(0f, 1f)
        val filledX = exactFillX.toInt()
        val subPixelFraction = exactFillX - filledX

        graphics.fill(x1, y, filledX, y + height, Colors.withAlpha(0xFFFFFFFF.toInt(), alpha))

        if (filledX < x2) {
            graphics.fill(
                filledX, y, filledX + 1, y + height,
                Colors.withAlpha(0xFFFFFFFF.toInt(), alpha * subPixelFraction),
            )
        }
    }
}