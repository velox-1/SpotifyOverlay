package com.velox.spotifyoverlay.anim

class MarqueeText(
    private val speed: Float = 15f,
    private val pauseTimeMs: Long = 1500L
) {

    private val endPauseMs = 1500L

    private var lastText = ""
    private var startTime = System.currentTimeMillis()

    fun resetIfChanged(text: String) {
        val normalized = text.trim()

        if (normalized != lastText) {
            lastText = normalized
            startTime = System.currentTimeMillis()
        }
    }

    fun offset(textWidth: Int, containerWidth: Int): Int {
        if (textWidth <= containerWidth) return 0

        val elapsed = System.currentTimeMillis() - startTime

        if (elapsed < pauseTimeMs) {
            return 0
        }

        val scrollTime = elapsed - pauseTimeMs
        val maxOffset = textWidth - containerWidth

        val scrollDurationMs =
            (maxOffset / speed * 1000).toLong()

        if (scrollTime > scrollDurationMs + endPauseMs) {
            startTime = System.currentTimeMillis()
            return 0
        }

        return -(
            ((scrollTime / 1000f) * speed)
                .toInt()
                .coerceIn(0, maxOffset)
        )
    }
}