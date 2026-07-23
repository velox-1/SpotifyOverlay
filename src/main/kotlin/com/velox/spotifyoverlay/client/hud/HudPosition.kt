package com.velox.spotifyoverlay.client.hud

import com.velox.spotifyoverlay.client.config.HudAnchor

object HudPosition {

    fun calculateX(
        anchor: HudAnchor,
        anchorX: Int,
        width: Int
    ): Int {

        return when (anchor) {

            HudAnchor.LEFT ->
                anchorX

            HudAnchor.CENTER ->
                anchorX - width / 2

            HudAnchor.RIGHT ->
                anchorX - width

        }
    }


    fun detectAnchor(
        x: Int,
        width: Int,
        screenWidth: Int
    ): HudAnchor {

        val center = x + width / 2

        return when {

            center < screenWidth / 3 ->
                HudAnchor.LEFT

            center > screenWidth * 2 / 3 ->
                HudAnchor.RIGHT

            else ->
                HudAnchor.CENTER
        }
    }
}