package com.velox.spotifyoverlay.client.gui

import com.velox.spotifyoverlay.client.config.ConfigManager
import com.velox.spotifyoverlay.client.config.HudConfig
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.CycleButton
import com.velox.spotifyoverlay.client.gui.HudEditorScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

class SpotifyOverlayScreen : Screen(
    Component.literal("Spotify Overlay Settings")
) {


    override fun init() {
        super.init()

        // Enable / Disable toggle
        addRenderableWidget(
            CycleButton.onOffBuilder(HudConfig.enabled)
                .create(
                    width / 2 - 100,
                    60,
                    200,
                    20,
                    Component.literal("Overlay")
                ) { _, value ->
                    HudConfig.enabled = value
                    println("Overlay enabled: $value")
                }
    )

        // Corner radius slider
        addRenderableWidget(
            OverlaySlider(
                width / 2 - 100,
                80,
                200,
                20,
                label = "Corner Radius",
                min = 0f,
                max = 12f,
                initialValue = HudConfig.cornerRadius.toFloat(),
                toDisplay = { "${it.toInt()}px" }
            ) { newValue ->
                HudConfig.cornerRadius = newValue.toInt()
            }
        )

        // Profanity filter toggle
        addRenderableWidget(
            CycleButton.onOffBuilder(HudConfig.profanityFilterEnabled)
                .create(
                    width / 2 - 100,
                    110,
                    200,
                    20,
                    Component.literal("Profanity Filter")
                ) { _, value ->
                    HudConfig.profanityFilterEnabled = value
                    println("Profanity filter enabled: $value")
                }
        )

        // Move Overlay button
        addRenderableWidget(
            Button.builder(
                Component.literal("Move Overlay")
            ) {
                println("Opening HUD editor")

                minecraft?.setScreen(
                    HudEditorScreen()
                )
            }
            .bounds(
            width / 2 - 100,
            140,
            200,
            20
        )
            .build()
        )

        // Close button
        addRenderableWidget(
            Button.builder(
                Component.literal("Done")
            ) {
                onClose()
            }
            .bounds(
                width / 2 - 100,
                height - 40,
                200,
                20
            )
            .build()
        )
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
            "SpotifyOverlay Settings",
            width / 2 - 70,
            30,
            0xFFFFFF,
            true
        )
    }


    override fun onClose() {
        ConfigManager.save()
        minecraft?.setScreen(null)
    }
}