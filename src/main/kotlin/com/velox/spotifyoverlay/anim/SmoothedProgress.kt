package com.velox.spotifyoverlay.anim

import kotlin.math.abs

/**
 * Turns potentially-noisy raw position reports from [com.velox.spotifyoverlay.state.PlaybackState]
 * into a smooth, continuously-forward-moving position for the HUD to render.
 *
 * We deliberately do NOT extrapolate from "reported position + elapsed time since it was
 * captured" — that inherits whatever timing imprecision the OS/SMTC has for a given piece
 * of media (which turned out to vary track-to-track). Instead this advances its own local
 * clock every single frame (so motion is always fluid, independent of poll cadence), and
 * only nudges toward each fresh poll result by a small fraction — unless the gap is large
 * enough to be a genuine seek or track change, in which case it snaps immediately.
 */
class SmoothedProgress {
    private var displayedMs: Double = 0.0
    private var lastFrameAtMillis: Long = System.currentTimeMillis()
    private var trackKey: String? = null
    private var lastSeenReportedMs: Long = -1L

    companion object {
        // Gaps at or above this are treated as a real seek/track change and applied instantly.
        private const val SEEK_JUMP_MS = 2000.0
        // Gaps below that are treated as noise and closed gradually — this fraction of the
        // remaining gap is closed every time a *new* poll result arrives.
        private const val CORRECTION_RATE = 0.25
    }

    /**
     * Call once per rendered frame. [trackKey] should uniquely identify the current track
     * (e.g. "title|artist|durationMs") so a track change resets cleanly instead of smoothing
     * across two different songs. Returns the position (ms) to render this frame.
     */
    fun update(trackKey: String?, reportedPositionMs: Long, durationMs: Long, isPlaying: Boolean): Long {
        val now = System.currentTimeMillis()
        val dt = (now - lastFrameAtMillis).coerceAtLeast(0)
        lastFrameAtMillis = now

        if (trackKey != this.trackKey) {
            // New track (or first call ever) — nothing to smooth yet, just snap.
            this.trackKey = trackKey
            displayedMs = reportedPositionMs.toDouble()
            lastSeenReportedMs = reportedPositionMs
            return displayedMs.toLong()
        }

        if (isPlaying) {
            displayedMs += dt // always keep moving forward, every frame, regardless of poll cadence
        }

        // Only correct when a *new* poll result has actually arrived — the raw reported
        // position is constant between ~800ms polls, so re-checking every frame would just
        // fight the line above and drag it backwards.
        if (reportedPositionMs != lastSeenReportedMs) {
            lastSeenReportedMs = reportedPositionMs
            val error = reportedPositionMs - displayedMs
            displayedMs += if (!isPlaying || abs(error) >= SEEK_JUMP_MS) {
                error // paused, real seek, or track jump: snap straight to ground truth
            } else {
                error * CORRECTION_RATE // small noise: ease it out over the next few polls
            }
        }

        return displayedMs.coerceIn(0.0, durationMs.coerceAtLeast(0).toDouble()).toLong()
    }
}