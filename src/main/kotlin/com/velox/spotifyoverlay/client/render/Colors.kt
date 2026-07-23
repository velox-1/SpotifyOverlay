package com.velox.spotifyoverlay.client.hud

/** ARGB color helpers shared by HUD components. */
object Colors {
    /** Returns [argb] with its alpha channel scaled by [factor] (0f-1f), e.g. for fade animations. */
    fun withAlpha(argb: Int, factor: Float): Int {
        val originalAlpha = (argb ushr 24) and 0xFF
        val scaled = (originalAlpha * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 0xFF)
        return (scaled shl 24) or (argb and 0x00FFFFFF)
    }
}
