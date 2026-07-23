package com.velox.spotifyoverlay.client.hud.components

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.Font

object MarqueeText {

    fun render(
        graphics: GuiGraphicsExtractor,
        font: Font,
        text: String,
        x: Int,
        y: Int,
        maxWidth: Int,
        offset: Int,
        color: Int
    ) {
        graphics.enableScissor(
            x,
            y,
            x + maxWidth,
            y + font.lineHeight
        )

        graphics.text(
            font,
            text,
            x + offset,
            y,
            color,
            false
        )

        graphics.disableScissor()
    }
}