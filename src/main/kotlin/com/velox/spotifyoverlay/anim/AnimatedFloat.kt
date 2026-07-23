package com.velox.spotifyoverlay.anim

/**
 * A float that eases toward a target over [durationMs] instead of snapping.
 * Call [set] whenever the target changes, and [current] once per frame to
 * read the eased value. Built early (before album art / lyrics exist) so
 * every later feature — crossfades, slide-ins, lyric-line transitions —
 * plugs into this same primitive instead of reinventing it.
 */
class AnimatedFloat(initial: Float, private val durationMs: Long = 250L) {
    private var start = initial
    private var target = initial
    private var startTime = System.currentTimeMillis()

    fun set(newTarget: Float) {
        if (newTarget == target) return
        start = current()
        target = newTarget
        startTime = System.currentTimeMillis()
    }

    fun snapTo(value: Float) {
        start = value
        target = value
        startTime = System.currentTimeMillis()
    }

    fun current(): Float {
        val elapsed = System.currentTimeMillis() - startTime
        if (elapsed >= durationMs) return target
        val t = elapsed.toFloat() / durationMs.toFloat()
        val eased = 1f - (1f - t) * (1f - t) // ease-out quad
        return start + (target - start) * eased
    }

    fun isAnimating(): Boolean = current() != target
}
