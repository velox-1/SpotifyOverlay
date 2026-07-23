package com.velox.spotifyoverlay.lyrics

interface LyricsProvider {

    fun loadLyrics(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long?
    ): List<LyricLine>?

}