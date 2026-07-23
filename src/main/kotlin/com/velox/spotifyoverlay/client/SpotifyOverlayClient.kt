package com.velox.spotifyoverlay.client

import com.velox.spotifyoverlay.SpotifyOverlay
import com.velox.spotifyoverlay.client.config.ConfigManager
import com.velox.spotifyoverlay.client.gui.SpotifyOverlayScreen
import com.velox.spotifyoverlay.client.hud.NowPlayingHud
import com.velox.spotifyoverlay.client.hud.components.VolumeHud
import com.velox.spotifyoverlay.client.input.SpotifyKeybinds
import com.velox.spotifyoverlay.media.MediaBridge
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.Minecraft
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements


object SpotifyOverlayClient : ClientModInitializer {


    override fun onInitializeClient() {

        ConfigManager.load()

        SpotifyKeybinds.register()

        ClientPlayConnectionEvents.JOIN.register { _, _, _ ->

            println(
                "SpotifyOverlay: Joined world, starting helper"
            )

            MediaBridge.start()

        }


        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->

            println(
                "SpotifyOverlay: Left world, stopping helper"
            )

            MediaBridge.stop()

        }

        ClientLifecycleEvents.CLIENT_STOPPING.register {
            ConfigManager.save()
        }



        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            SpotifyOverlay.id("now_playing"),
                                              NowPlayingHud::render,
        )


        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            SpotifyOverlay.id("volume_hud"),
                                              VolumeHud::render,
        )



        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->


            dispatcher.register(

                ClientCommands.literal("spotifyoverlay")

                .executes {


                    println(
                        "SpotifyOverlay command executed"
                    )


                    Minecraft.getInstance().execute {

                        Minecraft.getInstance()
                        .setScreen(
                            SpotifyOverlayScreen()
                        )

                    }


                    1
                }

            )

        }




        /*
         * Cleanup SpotifyOverlayHelper.exe when Minecraft exits.
         *
         * Without this, closing Minecraft directly can leave
         * SpotifyOverlayHelper.exe running in the background.
         */
        Runtime.getRuntime()
        .addShutdownHook(
            Thread {

                println(
                    "SpotifyOverlay shutting down"
                )


                try {

                    MediaBridge.stop()

                } catch (e: Exception) {

                    println(
                        "Failed stopping MediaBridge: ${e.message}"
                    )

                }

            }
        )

    }

}
