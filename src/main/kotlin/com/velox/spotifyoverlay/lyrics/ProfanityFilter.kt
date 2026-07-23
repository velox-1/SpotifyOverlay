package com.velox.spotifyoverlay.lyrics

import com.velox.spotifyoverlay.client.config.HudConfig

/**
 * Applied at render time only (see LyricsPanel) — LyricLine/LrcParser/LyricsState
 * always hold the real, unfiltered text, so toggling this setting doesn't require
 * re-fetching or re-parsing anything from LRCLIB.
 */
object ProfanityFilter {

    // Starting list — lowercase base forms only, matching is case-insensitive
    // and whole-word, so this is easy to extend later without touching the regex.
    private val bannedWords = setOf(
        "fuck", "shit", "bitch", "ass", "asshole", "dick", "cunt", "cock",
        "pussy", "bastard", "piss", "whore", "slut", "nigger", "nigga",
        "fag", "faggot"
    )

    // \b...\b enforces whole-word matches only, so this doesn't clip inside
    // unrelated words (e.g. "class", "assist", "grass" stay untouched).
    private val pattern = Regex(
        "\\b(" + bannedWords.joinToString("|") { Regex.escape(it) } + ")\\b",
        RegexOption.IGNORE_CASE
    )

    fun apply(text: String): String {
        if (!HudConfig.profanityFilterEnabled) return text

        return pattern.replace(text) { match ->
            "*".repeat(match.value.length)
        }
    }
}