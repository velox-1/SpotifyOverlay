package com.velox.spotifyoverlay.client.config

object HudConfig {

    var enabled = true

    var anchor = HudAnchor.LEFT

    var cornerRadius: Int = 4


    // HUD editor position
    var x: Int = 8
    var y: Int = 8


    // HUD editor scale
    var scale: Float = 1.0f


    // Volume HUD — independent position/anchor from the main HUD.
    // cornerRadius above is shared between both, not duplicated.
    var volumeHudAnchor = HudAnchor.CENTER

    // Sentinel meaning "no user-set position yet" — resolved to the real screen
    // center at render time (see VolumeHud.kt / HudEditorScreen.kt), since a fixed
    // pixel value can't be correct for every screen size / GUI scale. Once the user
    // drags the volume HUD, mouseDragged() overwrites this with a real value and
    // the sentinel never applies again.
    const val VOLUME_HUD_UNSET_X = Int.MIN_VALUE
    var volumeHudX: Int = VOLUME_HUD_UNSET_X
    var volumeHudY: Int = 190

    var profanityFilterEnabled: Boolean = true

}