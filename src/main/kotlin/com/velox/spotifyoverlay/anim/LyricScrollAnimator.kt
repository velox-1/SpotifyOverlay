package com.velox.spotifyoverlay.anim

class LyricScrollAnimator {

    private var lastIndex = -1

    private var startTime = 0L

    private val durationMs = 450L


    fun update(index: Int): Float {

        if (index != lastIndex) {
            lastIndex = index
            startTime = System.currentTimeMillis()
        }

        val elapsed =
            System.currentTimeMillis() - startTime

        val t =
            (elapsed.toFloat() / durationMs)
                .coerceIn(0f, 1f)

        return t * t * (3f - 2f * t)
    }
}