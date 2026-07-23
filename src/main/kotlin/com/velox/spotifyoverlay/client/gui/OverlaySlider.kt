package com.velox.spotifyoverlay.client.gui

import net.minecraft.client.gui.components.AbstractSliderButton
import net.minecraft.network.chat.Component

/**
 * Generic labeled slider used across the settings screen. Value is stored
 * internally as a normalized 0.0-1.0 double (Minecraft's slider convention)
 * and mapped to [min, max] for display and for the onChange callback.
 */
class OverlaySlider(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    private val label: String,
    private val min: Float,
    private val max: Float,
    initialValue: Float,
    private val toDisplay: (Float) -> String = { "%.1f".format(it) },
    private val onChange: (Float) -> Unit
) : AbstractSliderButton(
    x,
    y,
    width,
    height,
    Component.literal(""),
    ((initialValue - min) / (max - min)).toDouble().coerceIn(0.0, 1.0)
) {

    init {
        updateMessage()
    }

    private fun currentValue(): Float {
        return (min + (max - min) * value.toFloat())
    }

    override fun updateMessage() {
        message = Component.literal("$label: ${toDisplay(currentValue())}")
    }

    override fun applyValue() {
        onChange(currentValue())
    }
}