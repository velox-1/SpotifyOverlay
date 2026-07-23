package com.velox.spotifyoverlay.client.hud

import com.velox.spotifyoverlay.SpotifyOverlay
import com.velox.spotifyoverlay.anim.AnimatedFloat
import com.velox.spotifyoverlay.anim.MarqueeText as MarqueeState
import com.velox.spotifyoverlay.client.hud.components.MarqueeText
import com.velox.spotifyoverlay.anim.SmoothedProgress
import com.velox.spotifyoverlay.client.config.HudConfig
import com.velox.spotifyoverlay.client.hud.HudPosition
import com.velox.spotifyoverlay.client.hud.components.RoundedRect
import com.velox.spotifyoverlay.client.hud.components.ProgressBar
import com.velox.spotifyoverlay.client.hud.components.LyricsPanel
import com.velox.spotifyoverlay.lyrics.LyricsState
import com.velox.spotifyoverlay.lyrics.LyricsManager
import com.velox.spotifyoverlay.media.AlbumArt
import com.velox.spotifyoverlay.media.AlbumArtCache
import com.velox.spotifyoverlay.state.PlaybackState
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import kotlin.math.max

/**
 * Milestone-1/2 placeholder: proves the data pipeline (MediaBridge -> PlaybackState),
 * the render pipeline (HudElementRegistry), and the animation primitive all work
 * end to end. The real mockup layout (album art, lyrics panel) replaces the body
 * of [render] in later milestones, reusing [visibility] the same way.
 */
object NowPlayingHud {

    private const val END_PAUSE_MS = 1500L

    // Drives fade in/out for both the toggle key and tracks starting/stopping.
    // Every future component (album art crossfade, lyric line transitions) reuses
    // this same AnimatedFloat pattern rather than snapping values directly.
    private val visibility = AnimatedFloat(initial = 0f, durationMs = 250L)

    private val panelWidthAnimation = AnimatedFloat(
        initial = HudLayout.MIN_WIDTH.toFloat(),
                                                    durationMs = 300L
    )

    private val panelHeightAnimation = AnimatedFloat(
        initial = HudLayout.TOP_HEIGHT.toFloat(),
                                                     durationMs = 300L
    )

    // Owns the smoothed, continuously-advancing playback position shown by the progress
    // bar — see SmoothedProgress for why this isn't just PlaybackState's raw position.
    private val smoothedProgress = SmoothedProgress()

    private val titleMarquee = MarqueeState()
    private val artistMarquee = MarqueeState()

    fun render(graphics: GuiGraphicsExtractor, tickCounter: DeltaTracker) {
        val state = PlaybackState.snapshot()
        val shouldShow =
        HudConfig.enabled &&
        state.active

        visibility.set(if (shouldShow) 1f else 0f)

        val alpha = visibility.current()
        if (alpha <= 0.01f) return // fully faded out, nothing to draw

            // fadeScale is the existing appear/disappear pop animation (unrelated to the
            // user's HUD size preference). hudScale is HudConfig.scale, adjusted via the
            // scroll wheel in the editor. They're independent and both applied below.
            val fadeScale = 0.8f + 0.2f * alpha
            val hudScale = HudConfig.scale

            val minecraft = Minecraft.getInstance()
            val screenWidth = minecraft.window.guiScaledWidth
            val screenHeight = minecraft.window.guiScaledHeight

            val font = Minecraft.getInstance().font
            val title = state.title ?: "Unknown title"
            val artist = state.artist ?: "Unknown artist"

            var timeText = ""
            var timeTextWidth = 0
            var displayedPositionMs = 0L
            if (state.durationMs > 0) {
                val trackKey = "${state.title}|${state.artist}|${state.durationMs}"
                displayedPositionMs = smoothedProgress.update(
                    trackKey = trackKey,
                    reportedPositionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                )
                LyricsManager.onFrame(state)

                val currentTime = formatTime(displayedPositionMs)
                val totalTime = formatTime(state.durationMs)
                timeText = "$currentTime / $totalTime"
                timeTextWidth = font.width(timeText)
            }

            // Real (scaled) pixel dimensions — this is the "full layout rescale": the
            // panel, art box, padding, and gaps are actually that size, not a fixed-size
            // panel stretched via a pose transform after the fact.
            val targetPanelWidth = HudLayout.calculateWidth(hudScale, displayedPositionMs)
            panelWidthAnimation.set(targetPanelWidth.toFloat())
            val panelWidth = panelWidthAnimation.current().toInt()

            val targetPanelHeight = HudLayout.calculateHeight(hudScale)

            panelHeightAnimation.set(targetPanelHeight.toFloat())

            val panelHeight = panelHeightAnimation.current().toInt()

            val artSize = HudLayout.scaledArtSize(hudScale)
            val artPadding = HudLayout.scaledArtPadding(hudScale)
            val timerGap = HudLayout.scaledTimerGap(hudScale)

            // Small helper to scale the remaining fixed-pixel offsets (8px gaps, 6px
            // margins, etc.) consistently with everything else.
            fun s(px: Int) = (px * hudScale).toInt()

            // Single source of truth for anchor -> left-edge conversion, shared with the
            // editor preview, so the two can never disagree about where the HUD sits.
            val x = HudPosition.calculateX(
                HudConfig.anchor,
                HudConfig.x,
                panelWidth
            )

            val y = HudConfig.y

            val pose = graphics.pose()
            pose.pushMatrix()
            // Pivot the appear/disappear fade animation around the panel's actual center,
            // not the anchor point — otherwise CENTER/RIGHT anchored HUDs visibly slide
            // sideways while fading in. This is on top of the real scaled dimensions
            // above, not a substitute for them.
            val centerX = x + panelWidth / 2.0f
            val centerY = y + panelHeight / 2.0f
            pose.translate(centerX, centerY)
            pose.scale(fadeScale, fadeScale)
            pose.translate(-centerX, -centerY)

            // Draw background panel
            RoundedRect.render(
                graphics,
                x,
                y,
                panelWidth,
                panelHeight,
                HudConfig.cornerRadius,
                Colors.withAlpha(0xCC1A1A1A.toInt(), alpha)
            )

            // Get album art from cache
            val albumArt = AlbumArtCache.get(state.thumbnailBase64)

            // Draw album art or placeholder
            val artX = x + artPadding
            val topHeight = (HudLayout.TOP_HEIGHT * hudScale).toInt()

            val artY = y + (topHeight - artSize) / 2
            when (albumArt) {
                is AlbumArt.Ready -> {
                    val artPose = graphics.pose()
                    artPose.pushMatrix()
                    artPose.translate(artX.toFloat(), artY.toFloat())
                    artPose.scale(
                        artSize.toFloat() / albumArt.width,
                                  artSize.toFloat() / albumArt.height
                    )
                    graphics.blit(
                        RenderPipelines.GUI_TEXTURED,
                        albumArt.textureId,
                        0,
                        0,
                        0f,
                        0f,
                        albumArt.width,
                        albumArt.height,
                        albumArt.width,
                        albumArt.height,
                        Colors.withAlpha(0xFFFFFFFF.toInt(), alpha)
                    )
                    artPose.popMatrix()
                }
                is AlbumArt.Loading -> {
                    drawPlaceholder(graphics, artX, artY, artSize, artSize, alpha)
                }
                AlbumArt.Unavailable -> {
                    drawPlaceholder(graphics, artX, artY, artSize, artSize, alpha)
                }
            }

            // Adjust text position to account for art
            val textX =
            x + artPadding + artSize + s(HudLayout.ART_TEXT_GAP)

            val availableTextWidthReal = if (state.durationMs > 0) {
                panelWidth - (textX - x) - (timeTextWidth * hudScale).toInt() - timerGap - s(8)
            } else {
                panelWidth - (textX - x) - s(8)
            }

            // Title/artist text is drawn glyph-scaled (same translate+scale+draw-at-origin
            // pattern already used below for the timer), so it actually grows/shrinks with
            // the HUD instead of staying a fixed font size inside a resized box. The
            // marquee scroll math still works in the font's native units, so we convert
            // the real available width back into that local space before handing it off.
            val availableTextWidthLocal = if (hudScale > 0f) {
                (availableTextWidthReal / hudScale).toInt()
            } else {
                availableTextWidthReal
            }

            titleMarquee.resetIfChanged(title)
            val titleOffset = titleMarquee.offset(
                font.width(title),
                                                  availableTextWidthLocal
            )

            val titlePose = graphics.pose()
            titlePose.pushMatrix()
            titlePose.translate(textX.toFloat(), (y + s(8)).toFloat())
            titlePose.scale(hudScale, hudScale)
            MarqueeText.render(
                graphics,
                font,
                title,
                0,
                0,
                availableTextWidthLocal,
                titleOffset,
                Colors.withAlpha(0xFFFFFFFF.toInt(), alpha)
            )
            titlePose.popMatrix()

            artistMarquee.resetIfChanged(artist)
            val artistOffset = artistMarquee.offset(
                font.width(artist),
                                                    availableTextWidthLocal
            )

            val artistPose = graphics.pose()
            artistPose.pushMatrix()
            artistPose.translate(textX.toFloat(), (y + s(20)).toFloat())
            artistPose.scale(hudScale, hudScale)
            MarqueeText.render(
                graphics,
                font,
                artist,
                0,
                0,
                availableTextWidthLocal,
                artistOffset,
                Colors.withAlpha(0xFFAAAAAA.toInt(), alpha)
            )
            artistPose.popMatrix()

            if (state.durationMs > 0) {
                val progress = displayedPositionMs.toFloat() / state.durationMs.toFloat()

                // Position time text above progress bar, aligned to right side of panel.
                // 0.85 is the timer's own relative shrink; combined with hudScale so it
                // still tracks overall HUD size.
                val timerScale = 0.85f * hudScale

                val scaledTimeWidth = (timeTextWidth * timerScale).toInt()
                val timeX = x + panelWidth - s(8) - scaledTimeWidth
                val timeY = y + s(20)

                val timerPose = graphics.pose()
                timerPose.pushMatrix()

                timerPose.translate(timeX.toFloat(), timeY.toFloat())
                timerPose.scale(timerScale, timerScale)

                graphics.text(
                    font,
                    timeText,
                    0,
                    0,
                    Colors.withAlpha(0xFFFFFFFF.toInt(), alpha),
                              false
                )

                timerPose.popMatrix()

                ProgressBar.render(
                    graphics,
                    x1 = textX,
                    x2 = x + panelWidth - s(8),
                                   y = y + (HudLayout.TOP_HEIGHT * hudScale).toInt() - s(6),
                                   height = max(1, s(2)),
                                   progress = progress,
                                   alpha = alpha,
                )
            }

            // Status text vs. real synced lyrics, both drawn into the space
            // HudLayout.calculateHeight() already reserves below the progress bar.
            when (LyricsState.status) {

                LyricsState.Status.FETCHING,
                LyricsState.Status.NONE -> {

                    val statusText = if (LyricsState.status == LyricsState.Status.FETCHING) {
                        // Cycles 1-3 dots every 500ms: "Fetching lyrics." -> ".." -> "..." -> loop.
                        val dotCount = ((System.currentTimeMillis() / 500) % 3).toInt() + 1
                        "Fetching lyrics" + ".".repeat(dotCount)
                    } else {
                        "No synced lyrics"
                    }

                    val statusTextWidth = font.width(statusText)
                    val statusX = x + (panelWidth - (statusTextWidth * hudScale).toInt()) / 2

                    // Roughly vertically centers the ~9px-tall font line within STATUS_HEIGHT.
                    val verticalOffset = ((HudLayout.STATUS_HEIGHT - 9) / 2).coerceAtLeast(0)
                    val statusY = y + topHeight + s(verticalOffset)

                    val statusPose = graphics.pose()
                    statusPose.pushMatrix()
                    statusPose.translate(statusX.toFloat(), statusY.toFloat())
                    statusPose.scale(hudScale, hudScale)
                    graphics.text(
                        font,
                        statusText,
                        0,
                        0,
                        Colors.withAlpha(0xFF888888.toInt(), alpha),
                                  false
                    )
                    statusPose.popMatrix()
                }

                LyricsState.Status.FOUND -> {

                    LyricsPanel.render(
                        graphics,
                        centerX = x + panelWidth / 2,
                        topY = y + topHeight + s(HudLayout.LYRIC_TOP_PADDING),
                                       panelWidth = panelWidth,
                                       positionMs = displayedPositionMs,
                                       hudScale = hudScale,
                                       alpha = alpha
                    )
                }
            }

            pose.popMatrix()
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    private fun drawPlaceholder(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int, alpha: Float) {
        val placeholderPose = graphics.pose()
        placeholderPose.pushMatrix()
        placeholderPose.translate(x.toFloat(), y.toFloat())
        placeholderPose.scale(
            width.toFloat() / HudLayout.ART_SIZE,
                              height.toFloat() / HudLayout.ART_SIZE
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
            Colors.withAlpha(0xFFFFFFFF.toInt(), alpha)
        )
        placeholderPose.popMatrix()
    }
}
