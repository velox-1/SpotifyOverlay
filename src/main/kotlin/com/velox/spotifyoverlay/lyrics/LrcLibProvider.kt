package com.velox.spotifyoverlay.lyrics

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import kotlin.math.abs

/**
 * Blocking on purpose — [LyricsManager] is the only caller, and it always
 * invokes this from a background dispatcher, never the render thread.
 */
object LrclibProvider : LyricsProvider {

    private const val BASE_URL = "https://lrclib.net/api"

    private val client: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(8))
        .build()

    override fun loadLyrics(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long?
    ): List<LyricLine>? {

        val durationSec = durationMs?.let { (it / 1000).toInt() }

        // Exact match needs album + duration to be worth trying at all.
        if (album != null && durationSec != null) {
            val exact = tryExactMatch(title, artist, album, durationSec)
            if (exact != null) return exact
        }

        return tryFuzzySearch(title, artist, durationSec)
    }

    private fun tryExactMatch(
        title: String,
        artist: String,
        album: String,
        durationSec: Int
    ): List<LyricLine>? {

        val url = "$BASE_URL/get" +
            "?track_name=${encode(title)}" +
            "&artist_name=${encode(artist)}" +
            "&album_name=${encode(album)}" +
            "&duration=$durationSec"

        val body = get(url) ?: return null

        val json = runCatching {
            JsonParser.parseString(body).asJsonObject
        }.getOrNull() ?: return null

        return extractSynced(json)
    }

    private fun tryFuzzySearch(
        title: String,
        artist: String,
        durationSec: Int?
    ): List<LyricLine>? {

        val url = "$BASE_URL/search" +
            "?track_name=${encode(title)}" +
            "&artist_name=${encode(artist)}"

        val body = get(url) ?: return null

        val results: JsonArray = runCatching {
            JsonParser.parseString(body).asJsonArray
        }.getOrNull() ?: return null

        if (results.size() == 0) return null

        val best = if (durationSec != null) {
            results
                .map { it.asJsonObject }
                .minByOrNull { obj ->
                    val d = obj.get("duration")?.takeIf { !it.isJsonNull }?.asInt
                        ?: return@minByOrNull Int.MAX_VALUE
                    abs(d - durationSec)
                }
        } else {
            results[0].asJsonObject
        }

        return best?.let { extractSynced(it) }
    }

    private fun extractSynced(json: JsonObject): List<LyricLine>? {

        val instrumental = json.get("instrumental")
            ?.takeIf { !it.isJsonNull }
            ?.asBoolean == true

        if (instrumental) return emptyList() // valid "no lyrics" result, not a failure

        val synced = json.get("syncedLyrics")
            ?.takeIf { !it.isJsonNull }
            ?.asString

        if (synced.isNullOrBlank()) return null // no synced lyrics -> caller treats as NONE

        val parsed = LrcParser.parse(synced)

        return parsed.ifEmpty { null }
    }

    /** Returns the response body, or null on any non-200 / network failure. */
    private fun get(url: String): String? {

        return try {

            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "SpotifyOverlay Minecraft mod (LRCLIB client)")
                .GET()
                .build()

            val response = client.send(request, HttpResponse.BodyHandlers.ofString())

            if (response.statusCode() == 200) response.body() else null

        } catch (e: Exception) {
            null
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8)
}