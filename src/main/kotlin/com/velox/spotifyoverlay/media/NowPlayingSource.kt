package com.velox.spotifyoverlay.media

/**
 * A platform-specific way of finding out "what's playing right now", and of
 * sending playback commands back to it.
 *
 * `SmtcBridge` (in `media.windows`) and `MprisBridge` (in `media.linux`) are
 * the two implementations today; [MediaBridge] is the only place that picks
 * which one to use and the only place callers (like keybind handling) should
 * ever go through — nothing outside `media/` should import a platform bridge
 * directly.
 */
interface NowPlayingSource {
    /** Begin watching for playback changes. [onUpdate] may be called from a background thread. */
    fun start(onUpdate: (NowPlaying) -> Unit)

    /** Stop watching and release any resources (subprocesses, connections, etc). */
    fun stop()

    /**
     * Send a playback command. Recognized commands: "next", "previous",
     * "restart", "playpause", "volume_up", "volume_down" — matching what the
     * Windows helper's stdin protocol already accepts, so both bridges speak
     * the same vocabulary.
     */
    fun sendCommand(command: String)
}
