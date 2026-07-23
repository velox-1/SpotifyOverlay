package com.velox.spotifyoverlay.client.gui

import com.velox.spotifyoverlay.SpotifyOverlay
import com.velox.spotifyoverlay.client.config.HudConfig
import com.velox.spotifyoverlay.client.config.ConfigManager
import com.velox.spotifyoverlay.client.hud.HudPosition
import com.velox.spotifyoverlay.client.hud.VolumeHudLayout
import com.velox.spotifyoverlay.client.hud.components.RoundedRect
import com.velox.spotifyoverlay.client.hud.components.ProgressBar
import com.velox.spotifyoverlay.client.config.HudAnchor
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import com.velox.spotifyoverlay.client.hud.HudLayout
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import kotlin.math.max


class HudEditorScreen : Screen(
    Component.literal("Move Overlay")
) {

    companion object {
        private const val MIN_SCALE = 0.5f
        private const val MAX_SCALE = 1.5f
    }

    private enum class DragTarget { NONE, MAIN, VOLUME }

    private val hudWidth
    get() = HudLayout.calculateWidth()

    private val hudHeight
    get() = HudLayout.calculateHeight()

    private val volumeHudWidth
    get() = (VolumeHudLayout.WIDTH * HudConfig.scale).toInt()

    private val volumeHudHeight
    get() = (VolumeHudLayout.HEIGHT * HudConfig.scale).toInt()

    private var dragTarget = DragTarget.NONE

    private var dragOffsetX = 0
    private var dragOffsetY = 0

    // Resolves HudConfig.volumeHudX's "unset" sentinel to a real screen-space
    // value, mirroring VolumeHud.kt's render logic, so the editor's preview
    // and drag hitbox never disagree with where the HUD actually draws.
    private fun effectiveVolumeHudX(): Int {
        return if (HudConfig.volumeHudX == HudConfig.VOLUME_HUD_UNSET_X) {
            minecraft.window.guiScaledWidth / 2
        } else {
            HudConfig.volumeHudX
        }
    }


    override fun mouseClicked(
        event: MouseButtonEvent,
        doubleClick: Boolean
    ): Boolean {

        val mouseX = event.x
        val mouseY = event.y

        if (isInsideMainHud(mouseX, mouseY)) {
            dragTarget = DragTarget.MAIN

            val renderX = HudPosition.calculateX(
                HudConfig.anchor,
                HudConfig.x,
                hudWidth
            )

            dragOffsetX = mouseX.toInt() - renderX
            dragOffsetY = mouseY.toInt() - HudConfig.y

            return true
        }

        if (isInsideVolumeHud(mouseX, mouseY)) {
            dragTarget = DragTarget.VOLUME

            val renderX = HudPosition.calculateX(
                HudConfig.volumeHudAnchor,
                effectiveVolumeHudX(),
                                                 volumeHudWidth
            )

            dragOffsetX = mouseX.toInt() - renderX
            dragOffsetY = mouseY.toInt() - HudConfig.volumeHudY

            return true
        }

        return super.mouseClicked(event, doubleClick)
    }


    override fun mouseDragged(
        event: MouseButtonEvent,
        dx: Double,
        dy: Double
    ): Boolean {

        when (dragTarget) {

            DragTarget.MAIN -> {

                val screenWidth = minecraft.window.guiScaledWidth
                val screenHeight = minecraft.window.guiScaledHeight

                var newLeft = event.x - dragOffsetX
                var newY = event.y - dragOffsetY

                newLeft = newLeft.coerceIn(
                    0.0,
                    screenWidth.toDouble() - hudWidth
                )

                newY = newY.coerceIn(
                    0.0,
                    screenHeight.toDouble() - hudHeight
                )

                val newAnchor = HudPosition.detectAnchor(
                    newLeft.toInt(),
                                                         hudWidth,
                                                         screenWidth
                )

                HudConfig.anchor = newAnchor

                HudConfig.x = when (newAnchor) {
                    HudAnchor.LEFT -> newLeft.toInt()
                    HudAnchor.CENTER -> (newLeft + hudWidth / 2).toInt()
                    HudAnchor.RIGHT -> (newLeft + hudWidth).toInt()
                }

                HudConfig.y = newY.toInt()

                return true
            }

            DragTarget.VOLUME -> {

                val screenWidth = minecraft.window.guiScaledWidth
                val screenHeight = minecraft.window.guiScaledHeight

                var newLeft = event.x - dragOffsetX
                var newY = event.y - dragOffsetY

                newLeft = newLeft.coerceIn(
                    0.0,
                    screenWidth.toDouble() - volumeHudWidth
                )

                newY = newY.coerceIn(
                    0.0,
                    screenHeight.toDouble() - volumeHudHeight
                )

                val newAnchor = HudPosition.detectAnchor(
                    newLeft.toInt(),
                                                         volumeHudWidth,
                                                         screenWidth
                )

                HudConfig.volumeHudAnchor = newAnchor

                HudConfig.volumeHudX = when (newAnchor) {
                    HudAnchor.LEFT -> newLeft.toInt()
                    HudAnchor.CENTER -> (newLeft + volumeHudWidth / 2).toInt()
                    HudAnchor.RIGHT -> (newLeft + volumeHudWidth).toInt()
                }

                HudConfig.volumeHudY = newY.toInt()

                return true
            }

            DragTarget.NONE -> {}
        }

        return super.mouseDragged(event, dx, dy)
    }


    override fun mouseReleased(
        event: MouseButtonEvent
    ): Boolean {

        dragTarget = DragTarget.NONE

        return super.mouseReleased(event)
    }

    override fun mouseScrolled(
        mouseX: Double,
        mouseY: Double,
        scrollX: Double,
        scrollY: Double
    ): Boolean {

        if (isInsideMainHud(mouseX, mouseY) || isInsideVolumeHud(mouseX, mouseY)) {

            val step = 0.05f

            val delta = if (scrollY > 0) step else -step

            HudConfig.scale = (HudConfig.scale + delta)
            .coerceIn(MIN_SCALE, MAX_SCALE)

            return true
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
    }

    private fun isInsideMainHud(
        mouseX: Double,
        mouseY: Double
    ): Boolean {

        val renderX = HudPosition.calculateX(
            HudConfig.anchor,
            HudConfig.x,
            hudWidth
        )

        return mouseX >= renderX &&
        mouseX <= renderX + hudWidth &&
        mouseY >= HudConfig.y &&
        mouseY <= HudConfig.y + hudHeight
    }

    private fun isInsideVolumeHud(
        mouseX: Double,
        mouseY: Double
    ): Boolean {

        val renderX = HudPosition.calculateX(
            HudConfig.volumeHudAnchor,
            effectiveVolumeHudX(),
                                             volumeHudWidth
        )

        return mouseX >= renderX &&
        mouseX <= renderX + volumeHudWidth &&
        mouseY >= HudConfig.volumeHudY &&
        mouseY <= HudConfig.volumeHudY + volumeHudHeight
    }

    override fun extractRenderState(
        graphics: GuiGraphicsExtractor,
        mouseX: Int,
        mouseY: Int,
        delta: Float
    ) {

        super.extractRenderState(
            graphics,
            mouseX,
            mouseY,
            delta
        )


        graphics.text(
            font,
            "Drag the HUD or volume bar to move it",
            10,
            10,
            0xFFFFFF,
            true
        )

        // HUD Preview
        val previewX = HudPosition.calculateX(
            HudConfig.anchor,
            HudConfig.x,
            hudWidth
        )
        val previewY = HudConfig.y

        val previewScale = HudConfig.scale
        fun s(px: Int) = (px * previewScale).toInt()

        RoundedRect.render(
            graphics,
            previewX,
            previewY,
            hudWidth,
            hudHeight,
            HudConfig.cornerRadius,
            0xCC1A1A1A.toInt()
        )

        // Album art placeholder — same texture NowPlayingHud draws in-game,
        // so the preview doesn't show a plain gray box that never appears
        // during real gameplay.
        val artBoxX = previewX + s(4)
        val artBoxY = previewY + s(4)
        val artBoxSize = s(36) - s(4)

        val artPose = graphics.pose()
        artPose.pushMatrix()
        artPose.translate(artBoxX.toFloat(), artBoxY.toFloat())
        artPose.scale(
            artBoxSize.toFloat() / HudLayout.ART_SIZE,
                      artBoxSize.toFloat() / HudLayout.ART_SIZE
        )
        graphics.blit(
            RenderPipelines.GUI_TEXTURED,
            SpotifyOverlay.PLACEHOLDER_TEXTURE,
            0,
            0,
            0f,
            0f,
            HudLayout.ART_SIZE,
            HudLayout.ART_SIZE,
            HudLayout.ART_SIZE,
            HudLayout.ART_SIZE,
            0xFFFFFFFF.toInt()
        )
        artPose.popMatrix()

        // Title
        graphics.text(
            font,
            "SpotifyOverlay",
            previewX + s(44),
                      previewY + s(8),
                      0xFFFFFFFF.toInt(),
                      false
        )

        // Artist
        graphics.text(
            font,
            "SpotifyOverlay",
            previewX + s(44),
                      previewY + s(20),
                      0xFFAAAAAA.toInt(),
                      false
        )

        // Progress bar
        ProgressBar.render(
            graphics,
            previewX + s(44),
                           previewX + hudWidth - s(8),
                           previewY + hudHeight - s(6),
                           max(1, s(2)),
                           0.45f,
                           1f
        )

        // Volume HUD preview
        val volumePreviewX = HudPosition.calculateX(
            HudConfig.volumeHudAnchor,
            effectiveVolumeHudX(),
                                                    volumeHudWidth
        )
        val volumePreviewY = HudConfig.volumeHudY

        RoundedRect.render(
            graphics,
            volumePreviewX,
            volumePreviewY,
            volumeHudWidth,
            volumeHudHeight,
            HudConfig.cornerRadius,
            0xCC1A1A1A.toInt()
        )

        val volumeLabel = "Volume"
        val volumeLabelWidth = font.width(volumeLabel)
        graphics.text(
            font,
            volumeLabel,
            volumePreviewX + (volumeHudWidth - (volumeLabelWidth * previewScale).toInt()) / 2,
                      volumePreviewY + s(VolumeHudLayout.LABEL_TOP),
                      0xFFFFFFFF.toInt(),
                      false
        )

        ProgressBar.render(
            graphics,
            volumePreviewX + s(VolumeHudLayout.BAR_SIDE_PADDING),
                           volumePreviewX + volumeHudWidth - s(VolumeHudLayout.BAR_SIDE_PADDING),
                           volumePreviewY + s(VolumeHudLayout.BAR_TOP),
                           max(1, s(VolumeHudLayout.BAR_HEIGHT)),
                           0.6f,
                           1f
        )
    }


    override fun onClose() {
        ConfigManager.save()

        minecraft?.setScreen(
            SpotifyOverlayScreen()
        )
    }
}
