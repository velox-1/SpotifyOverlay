package com.velox.spotifyoverlay.client.hud.components

import com.velox.spotifyoverlay.anim.AnimatedFloat
import com.velox.spotifyoverlay.client.config.HudConfig
import com.velox.spotifyoverlay.client.hud.Colors
import com.velox.spotifyoverlay.client.hud.HudPosition
import com.velox.spotifyoverlay.client.hud.VolumeHudLayout
import com.velox.spotifyoverlay.state.PlaybackState
import net.minecraft.client.Minecraft
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.abs
import kotlin.math.max

/**
 * Small "Volume" HUD, mirroring NowPlayingHud's structure but much simpler:
 * pops up whenever the reported Spotify volume changes (keybind press, or
 * changed from Spotify's own UI), shows for SHOW_DURATION_MS, then fades out.
 * Position/anchor are independent of the main HUD (HudConfig.volumeHudX/Y),
 * but it shares HudConfig.cornerRadius so both panels stay visually consistent.
 */
object VolumeHud {

    private const val SHOW_DURATION_MS = 1500L

    private val visibility = AnimatedFloat(initial = 0f, durationMs = 150L)

    private var lastVolume = -1f
    private var lastShownAt = 0L
    private var initialized = false

    fun render(
        graphics: GuiGraphicsExtractor,
        tickCounter: DeltaTracker
    ) {

        val state = PlaybackState.snapshot()

        if (!state.active) {
            // Nothing playing means nothing to control — don't leave a stale
            // bar showing (or mid-fade) once playback stops.
            visibility.snapTo(0f)
            initialized = false
            return
        }

        val currentVolume = state.volume

        if (!initialized) {
            // First frame we observe a volume value: remember it, but don't
            // treat "no known volume yet" -> "known volume" as a change that
            // should pop the HUD up on its own.
            lastVolume = currentVolume
            initialized = true
        } else if (abs(currentVolume - lastVolume) > 0.001f) {
            lastVolume = currentVolume
            lastShownAt = System.currentTimeMillis()
        }

        val shouldShow =
            System.currentTimeMillis() - lastShownAt < SHOW_DURATION_MS

        visibility.set(if (shouldShow) 1f else 0f)

        val alpha = visibility.current()

        if (alpha <= 0.01f) return

        val hudScale = HudConfig.scale

        fun s(px: Int) = (px * hudScale).toInt()

        val width = s(VolumeHudLayout.WIDTH)
        val height = s(VolumeHudLayout.HEIGHT)

        val screenWidth = Minecraft.getInstance().window.guiScaledWidth
        val configuredX = if (HudConfig.volumeHudX == HudConfig.VOLUME_HUD_UNSET_X) {
            screenWidth / 2
        } else {
            HudConfig.volumeHudX
        }

        val x = HudPosition.calculateX(
            HudConfig.volumeHudAnchor,
            configuredX,
            width
        )

        val y = HudConfig.volumeHudY

        RoundedRect.render(
            graphics,
            x,
            y,
            width,
            height,
            HudConfig.cornerRadius,
            Colors.withAlpha(0xCC1A1A1A.toInt(), alpha)
        )

        val font = Minecraft.getInstance().font
        val label = "Volume"
        val labelWidth = font.width(label)
        val labelX = x + (width - (labelWidth * hudScale).toInt()) / 2
        val labelY = y + s(VolumeHudLayout.LABEL_TOP)

        val pose = graphics.pose()
        pose.pushMatrix()
        pose.translate(labelX.toFloat(), labelY.toFloat())
        pose.scale(hudScale, hudScale)
        graphics.text(
            font,
            label,
            0,
            0,
            Colors.withAlpha(0xFFFFFFFF.toInt(), alpha),
            false
        )
        pose.popMatrix()

        val barX1 = x + s(VolumeHudLayout.BAR_SIDE_PADDING)
        val barX2 = x + width - s(VolumeHudLayout.BAR_SIDE_PADDING)
        val barY = y + s(VolumeHudLayout.BAR_TOP)
        val barHeight = max(1, s(VolumeHudLayout.BAR_HEIGHT))

        ProgressBar.render(
            graphics,
            barX1,
            barX2,
            barY,
            barHeight,
            currentVolume,
            alpha
        )
    }
}