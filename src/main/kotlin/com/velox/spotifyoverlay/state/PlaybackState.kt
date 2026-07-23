package com.velox.spotifyoverlay.state

import com.velox.spotifyoverlay.media.NowPlaying
import java.util.concurrent.atomic.AtomicReference

/**
 * Latest known playback snapshot, written by whichever [com.velox.spotifyoverlay.media.NowPlayingSource]
 * is active (from a background thread) and read every frame by the HUD (on the render thread).
 *
 * This holds the raw, un-smoothed snapshot as reported by the backend. For a rendering-ready
 * position that moves smoothly frame-to-frame instead of stepping once per ~800ms poll, see
 * [com.velox.spotifyoverlay.anim.SmoothedProgress] — deliberately kept separate from this class
 * since smoothing is a rendering concern, not a playback-state concern.
 */
object PlaybackState {
    private val current = AtomicReference(NowPlaying.INACTIVE)

    fun update(snapshot: NowPlaying) {
        current.set(snapshot)
    }

    fun snapshot(): NowPlaying = current.get()
}