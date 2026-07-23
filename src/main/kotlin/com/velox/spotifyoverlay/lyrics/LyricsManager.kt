package com.velox.spotifyoverlay.lyrics

import com.velox.spotifyoverlay.media.NowPlaying
import kotlinx.coroutines.*

object LyricsManager {

    private var currentTrackKey: String? = null

    private var fetchJob: Job? = null

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )


    fun onFrame(state: NowPlaying) {

        if (!state.active ||
            state.title == null ||
            state.artist == null ||
            state.durationMs <= 0
        ) {
            return
        }


        val trackKey =
            "${state.title}|${state.artist}|${state.durationMs}"


        if (trackKey == currentTrackKey) {
            return
        }


        currentTrackKey = trackKey

        fetchJob?.cancel()

        LyricsState.clear()
        LyricsState.setFetching()


        fetchJob = scope.launch {

            val lyrics = try {

                LrclibProvider.loadLyrics(
                    title = state.title,
                    artist = state.artist,
                    album = state.album,
                    durationMs = state.durationMs
                )

            } catch (_: Exception) {
                null
            }


            // Prevent stale fetches overwriting newer songs
            if (currentTrackKey != trackKey) {
                return@launch
            }


            LyricsState.update(
                lyrics ?: emptyList()
            )
        }
    }
}