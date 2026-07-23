package com.velox.spotifyoverlay

import net.fabricmc.api.ModInitializer
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory

object SpotifyOverlay : ModInitializer {
	const val MOD_ID: String = "spotifyoverlay"

	private val LOGGER = LoggerFactory.getLogger(MOD_ID)

	override fun onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Hello Fabric world!")
	}

	fun id(path: String): Identifier
	= Identifier.fromNamespaceAndPath(MOD_ID, path)

	// Single source of truth for the album art placeholder texture, so
	// NowPlayingHud (real HUD) and HudEditorScreen (preview) can't silently
	// drift apart if this path ever changes.
	val PLACEHOLDER_TEXTURE: Identifier = id("textures/gui/spotify_logo_placeholder.png")
}
