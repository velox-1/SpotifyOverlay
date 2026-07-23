package com.velox.spotifyoverlay.client.input

import com.velox.spotifyoverlay.media.MediaBridge
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.client.KeyMapping
import net.minecraft.resources.Identifier
import org.lwjgl.glfw.GLFW


object SpotifyKeybinds {

    private var lastVolumeChange = 0L

    lateinit var nextSong: KeyMapping
    lateinit var previousSong: KeyMapping
    lateinit var restartSong: KeyMapping
    lateinit var playPause: KeyMapping
    lateinit var volumeUp: KeyMapping
    lateinit var volumeDown: KeyMapping


    fun register() {

        val category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(
                "spotifyoverlay",
                "spotify"
            )
        )


        nextSong =
            KeyMappingHelper.registerKeyMapping(
                KeyMapping(
                    "key.spotifyoverlay.next_song",
                    GLFW.GLFW_KEY_RIGHT,
                    category
                )
            )


        previousSong =
            KeyMappingHelper.registerKeyMapping(
                KeyMapping(
                    "key.spotifyoverlay.previous_song",
                    GLFW.GLFW_KEY_LEFT,
                    category
                )
            )


        restartSong =
            KeyMappingHelper.registerKeyMapping(
                KeyMapping(
                    "key.spotifyoverlay.restart_song",
                    GLFW.GLFW_KEY_DOWN,
                    category
                )
            )


        playPause =
            KeyMappingHelper.registerKeyMapping(
                KeyMapping(
                    "key.spotifyoverlay.play_pause",
                    GLFW.GLFW_KEY_UP,
                    category
                )
            )


        volumeUp =
            KeyMappingHelper.registerKeyMapping(
                KeyMapping(
                    "key.spotifyoverlay.volume_up",
                    GLFW.GLFW_KEY_PAGE_UP,
                    category
                )
            )

        volumeDown =
            KeyMappingHelper.registerKeyMapping(
                KeyMapping(
                    "key.spotifyoverlay.volume_down",
                    GLFW.GLFW_KEY_PAGE_DOWN,
                    category
                )
            )


        registerListeners()
    }



    private fun registerListeners() {

        ClientTickEvents.END_CLIENT_TICK.register { client ->


            while (nextSong.consumeClick()) {

                println("Spotify: next")
                MediaBridge.sendCommand("next")
            }


            while (previousSong.consumeClick()) {

                println("Spotify: previous")
                MediaBridge.sendCommand("previous")
            }


            while (restartSong.consumeClick()) {

                println("Spotify: restart")
                MediaBridge.sendCommand("restart")
            }


            while (playPause.consumeClick()) {

                println("Spotify: playpause")
                MediaBridge.sendCommand("playpause")
            }

            val now = System.currentTimeMillis()

            if (volumeUp.isDown && now - lastVolumeChange >= 50) {
                lastVolumeChange = now
                MediaBridge.sendCommand("volume_up")
            }

            if (volumeDown.isDown && now - lastVolumeChange >= 50) {
                lastVolumeChange = now
                MediaBridge.sendCommand("volume_down")
            }

        }
    }
}
