package com.velox.spotifyoverlay.client.hud.components

import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.sqrt

object RoundedRect {

    fun render(
        graphics: GuiGraphicsExtractor,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        radius: Int,
        color: Int
    ) {
        val r = radius.coerceAtMost(minOf(width, height) / 2)

        for (row in 0 until height) {

            val offset = horizontalOffset(
                row,
                height,
                r
            )

            graphics.fill(
                x + offset,
                y + row,
                x + width - offset,
                y + row + 1,
                color
            )
        }
    }


    private fun horizontalOffset(
        row: Int,
        height: Int,
        radius: Int
    ): Int {

        // Middle section: full width
        if (row >= radius && row < height - radius) {
            return 0
        }

        // Distance from the nearest horizontal edge
        val distanceFromEdge = if (row < radius) {
            row
        } else {
            height - row - 1
        }

        // Circle equation
        val x = radius - distanceFromEdge

        val circle = sqrt(
            maxOf(0, radius * radius - x * x).toDouble()
        )

        return radius - circle.toInt()
    }
}