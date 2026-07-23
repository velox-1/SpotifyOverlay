package com.velox.spotifyoverlay.media

/**
 * A single snapshot of "what's playing right now", as reported by whichever
 * platform backend is active (Windows SMTC today, Linux MPRIS later).
 *
 * [capturedAtMillis] is the wall-clock time (System.currentTimeMillis()) at
 * which [positionMs] was known to be accurate — this is what lets the HUD
 * interpolate a smooth, up-to-the-frame position instead of only updating
 * whenever a new snapshot arrives.
 */
data class NowPlaying(
    val active: Boolean,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val thumbnailBase64: String? = null,
    val volume: Float = 0f,
    val capturedAtMillis: Long = System.currentTimeMillis(),
) {
    companion object {
        val INACTIVE = NowPlaying(active = false)
    }
}
