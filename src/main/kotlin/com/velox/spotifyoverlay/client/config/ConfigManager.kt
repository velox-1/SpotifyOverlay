package com.velox.spotifyoverlay.client.config

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory
import java.io.IOException
import java.nio.file.Files
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/**
 * Reads/writes HudConfig to .minecraft/config/spotifyoverlay.json.
 * load() must run before the first HUD frame; save() is called both on
 * explicit user changes (editor close) and as a safety net on client shutdown.
 */
object ConfigManager {

    private val LOGGER = LoggerFactory.getLogger("SpotifyOverlay/Config")

    private val gson = GsonBuilder().setPrettyPrinting().create()

    private val configPath = FabricLoader.getInstance()
        .configDir
        .resolve("spotifyoverlay.json")

    fun load() {
        try {
            if (!configPath.exists()) {
                // First run: nothing on disk yet. HudConfig already holds its own
                // defaults, so just write them out now for the user to find/edit.
                save()
                return
            }

            val data = gson.fromJson(configPath.readText(), HudConfigData::class.java)
                ?: return

            applyTo(data)

        } catch (e: Exception) {
            // A corrupt or hand-edited-wrong config file shouldn't crash the client —
            // fall back to whatever defaults HudConfig already has and carry on.
            LOGGER.warn("Failed to load SpotifyOverlay config, using defaults", e)
        }
    }

    fun save() {
        try {
            val data = HudConfigData(
                enabled = HudConfig.enabled,
                anchor = HudConfig.anchor,
                cornerRadius = HudConfig.cornerRadius,
                x = HudConfig.x,
                y = HudConfig.y,
                scale = HudConfig.scale,
                volumeHudAnchor = HudConfig.volumeHudAnchor,
                volumeHudX = HudConfig.volumeHudX,
                volumeHudY = HudConfig.volumeHudY,
                profanityFilterEnabled = HudConfig.profanityFilterEnabled
            )

            configPath.parent?.let { Files.createDirectories(it) }
            configPath.writeText(gson.toJson(data))

        } catch (e: IOException) {
            LOGGER.warn("Failed to save SpotifyOverlay config", e)
        }
    }

    private fun applyTo(data: HudConfigData) {
        HudConfig.enabled = data.enabled
        HudConfig.anchor = data.anchor
        HudConfig.cornerRadius = data.cornerRadius
        HudConfig.x = data.x
        HudConfig.y = data.y
        HudConfig.scale = data.scale
        HudConfig.volumeHudAnchor = data.volumeHudAnchor
        HudConfig.volumeHudX = data.volumeHudX
        HudConfig.volumeHudY = data.volumeHudY
        HudConfig.profanityFilterEnabled = data.profanityFilterEnabled
    }
}