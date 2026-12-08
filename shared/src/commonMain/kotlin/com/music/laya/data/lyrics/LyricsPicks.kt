package com.music.laya.data.lyrics

import com.music.laya.data.settings.AppSettings
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/**
 * The provider picked by hand in the player's lyrics drawer, per track, for as long as the app runs.
 *
 * Every player keys its lyrics on the playing track, so leaving a song (for its music video, or for
 * another track) and coming back used to drop the pick and settle on the automatic choice again.
 * Kept here instead, where each platform's player and the lock screen's own lookup read it.
 */
object LyricsPicks {
    private val lock = SynchronizedObject()
    private val picks = mutableMapOf<String, LyricsSource>()

    /** Bumped on every pick, so a lookup running outside the player (the lock screen's) can redo its own. */
    val version = MutableStateFlow(0)

    private var loaded = false

    /**
     * How many hand-picked providers to keep. Same ceiling as the recording
     * cache in [LyricsRepository] keeps for ISRCs: a pick is a small entry,
     * and the oldest one going is the one least likely to be played again.
     */
    private const val MAX_PICKS = 100

    operator fun get(videoId: String): LyricsSource? {
        ensureLoaded()
        return synchronized(lock) { picks[videoId] }
    }

    operator fun set(videoId: String, source: LyricsSource) {
        ensureLoaded()
        synchronized(lock) {
            picks.remove(videoId)
            picks[videoId] = source
            if (picks.size > MAX_PICKS) picks.remove(picks.keys.first())
        }
        version.update { it + 1 }
        persist()
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val raw = runCatching { AppSettings.lyricsPicksJson.value }.getOrNull() ?: return
        val saved = runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return
        synchronized(lock) {
            picks.clear()
            saved.entries.forEach { (key, value) ->
                val name = runCatching { value.jsonPrimitive.content }.getOrNull() ?: return@forEach
                LyricsSource.entries.firstOrNull { it.name == name }?.let { picks[key] = it }
            }
        }
    }

    private fun persist() {
        if (!AppSettings.isInitialized) return
        runCatching {
            val encoded = Json.encodeToString(
                JsonObject.serializer(),
                JsonObject(synchronized(lock) { picks.mapValues { JsonPrimitive(it.value.name) } }),
            )
            AppSettings.setLyricsPicksJson(encoded)
        }
    }
}
