package com.velox.spotifyoverlay.media.linux

import com.velox.spotifyoverlay.media.NowPlaying
import com.velox.spotifyoverlay.media.NowPlayingSource
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.URI
import java.util.Base64
import java.util.concurrent.TimeUnit

class MprisBridge : NowPlayingSource {

    private val logger =
    LoggerFactory.getLogger("spotifyoverlay/mpris")

    private var running = false
    private var thread: Thread? = null

        // Fast tick drives volume/position so the HUD feels responsive (matching the
        // Windows helper's 100ms cadence closely enough); full metadata + art only
        // refresh every METADATA_EVERY_N_TICKS fast ticks, since those are far more
        // expensive (art involves a network fetch) and change far less often.
        private val fastPollMs = 150L
        private val metadataEveryNTicks = 7 // ~7 * 150ms ≈ 1s

        private var hasActiveSession = false
        private var cachedTitle: String? = null
            private var cachedArtist: String? = null
                private var cachedAlbum: String? = null
                    private var cachedIsPlaying = false
                    private var cachedDurationMs = 0L
                    private var cachedArtBase64 = ""

                    // Avoid re-downloading/re-encoding the same album art every metadata refresh.
                    private var lastArtUrl: String? = null
                        private var lastArtBase64: String = ""

                            // Unit separator — effectively never appears in real track metadata,
                            // so it's safe to split on even if a title contains odd punctuation.
                            private val fieldSeparator = "\u001F"

                            // Flatpak sandboxes hide the host's /usr/bin (so a plain "playerctl" call
                            // fails with "No such file or directory" even if it's installed on the host).
                            // /.flatpak-info is the standard marker for "we're inside a Flatpak sandbox";
                            // flatpak-spawn --host is the portal-sanctioned way to run a host command
                            // from inside one, with no new dependency and no user-side wrapper script.
                            private val commandPrefix: List<String> by lazy {
                                if (File("/.flatpak-info").exists()) {
                                    logger.info("Detected Flatpak sandbox, routing playerctl via flatpak-spawn --host")
                                    listOf("flatpak-spawn", "--host")
                                } else {
                                    emptyList()
                                }
                            }

                            override fun start(
                                onUpdate: (NowPlaying) -> Unit
                            ) {

                                if (running) {
                                    logger.warn("MprisBridge already running")
                                    return
                                }

                                running = true

                                thread = Thread({

                                    logger.info("Starting MPRIS bridge")

                                    var tick = 0

                                    while (running) {

                                        try {

                                            if (tick % metadataEveryNTicks == 0) {
                                                refreshMetadata()
                                            }

                                            onUpdate(buildSnapshot())

                                        } catch (e: Exception) {

                                            logger.warn("MPRIS error: {}", e.message)
                                            onUpdate(NowPlaying.INACTIVE)
                                        }

                                        tick++
                                        Thread.sleep(fastPollMs)
                                    }

                                }, "spotifyoverlay-mpris")

                                thread!!.isDaemon = true
                                thread!!.start()
                            }

                            override fun stop() {

                                logger.info("Stopping MPRIS bridge")

                                running = false
                                thread?.interrupt()
                                thread = null
                            }

                            /**
                             * The expensive part of a poll: title/artist/album/duration/art. Refreshed
                             * roughly once per second — cheap enough not to worry about, but too
                             * heavy (art involves a network fetch) to run on the fast tick.
                             */
                            private fun refreshMetadata() {

                                val format = listOf(
                                    "{{status}}", "{{title}}", "{{artist}}",
                                    "{{album}}", "{{mpris:length}}", "{{mpris:artUrl}}"
                                ).joinToString(fieldSeparator)

                                val metadataLine = runPlayerctl("metadata", "--format", format)

                                if (metadataLine == null) {
                                    hasActiveSession = false
                                    return
                                }

                                val parts = metadataLine.split(fieldSeparator)
                                if (parts.size < 6) {
                                    hasActiveSession = false
                                    return
                                }

                                cachedIsPlaying = parts[0].equals("Playing", ignoreCase = true)
                                cachedTitle = parts[1].ifBlank { null }
                                cachedArtist = parts[2].ifBlank { null }
                                cachedAlbum = parts[3].ifBlank { null }
                                cachedDurationMs = parts[4].toLongOrNull()?.let { it / 1000 } ?: 0L
                                cachedArtBase64 = resolveArt(parts[5])
                                hasActiveSession = true
                            }

                            /**
                             * The cheap part of a poll: position + volume, run on the fast tick so the
                             * HUD's progress bar and volume indicator feel live instead of stepping
                             * once per second.
                             */
                            private fun buildSnapshot(): NowPlaying {

                                if (!hasActiveSession) return NowPlaying.INACTIVE

                                    val positionSeconds =
                                    runPlayerctl("position")?.trim()?.toDoubleOrNull() ?: 0.0

                                    val volume =
                                    runPlayerctl("volume")?.trim()?.toFloatOrNull() ?: 0f

                                    return NowPlaying(
                                        active = true,
                                        title = cachedTitle,
                                        artist = cachedArtist,
                                        album = cachedAlbum,
                                        isPlaying = cachedIsPlaying,
                                        positionMs = (positionSeconds * 1000).toLong(),
                                                      durationMs = cachedDurationMs,
                                                      thumbnailBase64 = cachedArtBase64,
                                                      volume = volume,
                                    )
                            }

                            /**
                             * Resolves mpris:artUrl (a file:// or https:// URL) into base64-encoded
                             * bytes, matching the shape of the Windows helper's thumbnail field.
                             * Cached by URL so art is only fetched when the track actually changes.
                             */
                            private fun resolveArt(artUrl: String): String {

                                if (artUrl.isBlank()) {
                                    logger.warn("mpris:artUrl was blank/missing from playerctl metadata")
                                    return ""
                                }
                                if (artUrl == lastArtUrl) return lastArtBase64

                                    logger.info("Fetching album art from: {}", artUrl)

                                    val bytes = try {
                                        val uri = URI(artUrl)
                                        when (uri.scheme) {
                                            "file" -> File(uri).readBytes()
                                            "http", "https" -> uri.toURL().openStream().use { it.readBytes() }
                                            else -> {
                                                logger.warn("Unrecognized artUrl scheme: '{}'", uri.scheme)
                                                null
                                            }
                                        }
                                    } catch (e: Exception) {
                                        logger.warn(
                                            "Failed to fetch album art from '{}': {} - {}",
                                            artUrl, e.javaClass.simpleName, e.message
                                        )
                                        null
                                    }

                                    if (bytes != null) {
                                        logger.info("Fetched {} bytes of album art", bytes.size)
                                    }

                                    val encoded = bytes?.let { Base64.getEncoder().encodeToString(it) } ?: ""

                                    lastArtUrl = artUrl
                                    lastArtBase64 = encoded

                                    return encoded
                            }

                            override fun sendCommand(command: String) {

                                when (command) {

                                    "previous" -> {
                                        // Spotify's previous() restarts the current track if you're more
                                        // than a couple seconds in, like a CD player — matching the
                                        // Windows helper's workaround: force position to 0 first, wait
                                        // briefly, then skip, so Spotify always actually goes back a
                                        // track. Runs on its own thread so the delay never blocks the
                                        // render thread this is called from (via keybind handling).
                                        Thread({
                                            runControl("previous:reset-position", listOf("position", "0"))
                                            Thread.sleep(150)
                                            runControl("previous", listOf("previous"))
                                        }, "spotifyoverlay-mpris-previous").apply {
                                            isDaemon = true
                                            start()
                                        }
                                    }

                                    "next" -> runControl(command, listOf("next"))
                                    "playpause" -> runControl(command, listOf("play-pause"))
                                    // MPRIS position takes microseconds; 0 seeks to the start of the track.
                                    "restart" -> runControl(command, listOf("position", "0"))
                                    // playerctl supports a trailing +/- for a relative volume nudge,
                                    // matching the Windows helper's per-keypress 0.01 delta.
                                    "volume_up" -> runControl(command, listOf("volume", "0.01+"))
                                    "volume_down" -> runControl(command, listOf("volume", "0.01-"))

                                    else -> logger.warn("Unrecognized command: {}", command)
                                }
                            }

                            /**
                             * Runs `playerctl --player=spotify <args>` (via flatpak-spawn --host first,
                             * if sandboxed), logging exit code/output so failures are actually visible.
                             * [label] is just for logging — lets the two-step "previous" sequence log
                             * its sub-steps distinctly from a plain single-step command.
                             */
                            private fun runControl(label: String, args: List<String>) {

                                val fullArgs = commandPrefix + listOf("playerctl", "--player=spotify") + args
                                logger.info("Sending command '{}', running: {}", label, fullArgs.joinToString(" "))

                                try {
                                    val process = ProcessBuilder(fullArgs)
                                    .redirectErrorStream(true)
                                    .start()

                                    val finished = process.waitFor(2, TimeUnit.SECONDS)
                                    if (!finished) {
                                        logger.warn("Command '{}' timed out after 2s", label)
                                        process.destroyForcibly()
                                        return
                                    }

                                    val output = BufferedReader(InputStreamReader(process.inputStream))
                                    .readText()
                                    .trim()

                                    if (process.exitValue() == 0) {
                                        logger.info(
                                            "Command '{}' succeeded{}",
                                            label,
                                            if (output.isNotEmpty()) ", output: $output" else ""
                                        )
                                    } else {
                                        logger.warn(
                                            "Command '{}' failed, exitCode={}, output: {}",
                                            label, process.exitValue(), output
                                        )
                                    }
                                } catch (e: Exception) {
                                    warnIfMissingBinary(e)
                                    logger.warn(
                                        "Failed to send command '{}': {} - {}",
                                        label, e.javaClass.simpleName, e.message
                                    )
                                }
                            }

                            private var loggedMissingBinary = false

                            private fun warnIfMissingBinary(e: Exception) {
                                val missing = e is java.io.IOException &&
                                (e.message?.contains("No such file or directory") == true ||
                                e.message?.contains("Cannot run program") == true)

                                if (missing && !loggedMissingBinary) {
                                    loggedMissingBinary = true

                                    logger.error(
                                        "playerctl was not found. Linux media support requires it — install it via " +
                                        "your distro's package manager, e.g. 'sudo pacman -S playerctl', " +
                                        "'sudo apt install playerctl', or 'sudo dnf install playerctl', then restart Minecraft."
                                    )

                                    // Also surface this in chat — a user without playerctl installed
                                    // won't think to check logs/latest.log, they'll just think the mod
                                    // is broken. Dispatched via execute() since we're on the
                                    // background mpris polling thread here, not the render thread.
                                    Minecraft.getInstance().execute {
                                        Minecraft.getInstance().gui.getChat().addClientSystemMessage(
                                            Component.empty()
                                            .append(
                                                Component.literal("SpotifyOverlay")
                                                .withStyle(net.minecraft.ChatFormatting.GREEN)
                                            )
                                            .append(
                                                Component.literal(" >> ")
                                                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY)
                                            )
                                            .append(
                                                Component.literal(
                                                    "playerctl is required on Linux. Install it, then restart Minecraft. See the GitHub README for instructions."
                                                )
                                                .withStyle(net.minecraft.ChatFormatting.WHITE)
                                            )
                                        )
                                    }
                                }
                            }

                            /**
                             * Runs `playerctl --player=spotify <args>` (via flatpak-spawn --host first,
                             * if sandboxed) and returns the first line of stdout, or null if playerctl
                             * fails, times out, or no Spotify MPRIS session is currently available.
                             */
                            private fun runPlayerctl(vararg args: String): String? {
                                return try {
                                    val process = ProcessBuilder(
                                        commandPrefix + listOf("playerctl", "--player=spotify") + args
                                    ).start()

                                    val finished = process.waitFor(2, TimeUnit.SECONDS)
                                    if (!finished) {
                                        process.destroyForcibly()
                                        return null
                                    }

                                    if (process.exitValue() != 0) return null

                                        BufferedReader(InputStreamReader(process.inputStream)).readLine()

                                } catch (e: Exception) {
                                    warnIfMissingBinary(e)
                                    logger.warn("playerctl invocation failed: {}", e.message)
                                    null
                                }
                            }
}
