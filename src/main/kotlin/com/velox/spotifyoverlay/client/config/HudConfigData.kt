package com.velox.spotifyoverlay.client.config

/**
 * Plain serializable snapshot of HudConfig. Kept separate from HudConfig itself
 * (which stays a live, mutable `object` used everywhere else in the mod) so Gson
 * has a clean data shape to read/write without us annotating render-hot state.
 */
data class HudConfigData(
    val enabled: Boolean = true,
    val anchor: HudAnchor = HudAnchor.LEFT,
    val cornerRadius: Int = 4,
    val x: Int = 8,
    val y: Int = 8,
    val scale: Float = 1.0f,
    val volumeHudAnchor: HudAnchor = HudAnchor.CENTER,
    val volumeHudX: Int = HudConfig.VOLUME_HUD_UNSET_X,
    val volumeHudY: Int = 190,
    val profanityFilterEnabled: Boolean = true
)