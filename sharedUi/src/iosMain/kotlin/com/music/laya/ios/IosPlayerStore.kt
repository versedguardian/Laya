package com.music.laya.ios

import com.music.laya.data.model.PlaybackSourceType
import com.music.laya.data.model.QueueTier
import com.music.laya.data.model.Song
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import platform.Foundation.NSUserDefaults

/**
 * Restart snapshot of the queue, the iOS twin of Android's LastPlayed (same window: 25 back, 50 ahead).
 * Shuffle / repeat / AutoPlay already persist in AppSettings. The queue JSON is written on queue
 * changes only; position / duration are scalars, cheap enough for the progress cadence.
 */
internal object IosPlayerStore {
    class Snapshot(val songs: List<Song>, val index: Int, val positionMs: Long, val durationMs: Long)

    @Serializable
    private class Track(
        val id: String, val title: String, val artist: String, val artwork: String? = null,
        val duration: String? = null, val album: String? = null, val albumId: String? = null,
        val artistId: String? = null, val explicit: Boolean? = null, val video: Boolean = false,
        val tier: String = "CONTEXT", val entryId: String? = null, val radio: String? = null,
        val source: String? = null, val sourceType: String? = null, val sourceId: String? = null,
    )
    private fun Track.toSong(): Song = Song(
        videoId = id, title = title, artist = artist, thumbnailUrl = artwork,
        durationText = duration, albumName = album, albumId = albumId, artistId = artistId,
        isExplicit = explicit, isVideo = video,
        queueTier = runCatching { QueueTier.valueOf(tier) }.getOrDefault(QueueTier.CONTEXT),
        queueEntryId = entryId, radioName = radio, playbackSource = source,
        playbackSourceType = sourceType?.let { s -> runCatching { PlaybackSourceType.valueOf(s) }.getOrNull() },
        playbackSourceId = sourceId,
    )

    private fun Song.toTrack(): Track = Track(
        videoId, title, artist, thumbnailUrl, durationText, albumName, albumId,
        artistId, isExplicit, isVideo, queueTier.name, queueEntryId, radioName,
        playbackSource, playbackSourceType?.name, playbackSourceId,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val d get() = NSUserDefaults.standardUserDefaults
    private const val BACK = 25
    private const val AHEAD = 50
    private const val ORIGINALS_KEY = "ios_original_display"

    fun saveQueue(songs: List<Song>, index: Int) {
        if (songs.isEmpty()) return clear()
        pruneOriginals(songs.map { it.videoId }.toSet())
        val at = index.coerceIn(songs.indices)
        val from = (at - BACK).coerceAtLeast(0)
        val tracks = songs.subList(from, (at + 1 + AHEAD).coerceAtMost(songs.size)).map { it.toTrack() }
        d.setObject(json.encodeToString(tracks), "ios_last_queue")
        d.setInteger((at - from).toLong(), "ios_last_index")
    }

    fun saveState(positionMs: Long, durationMs: Long) {
        d.setInteger(positionMs.coerceAtLeast(0), "ios_last_position")
        d.setInteger(durationMs.coerceAtLeast(0), "ios_last_duration")
    }

    fun clear() {
        listOf("ios_last_queue", "ios_last_index", "ios_last_position", "ios_last_duration", ORIGINALS_KEY).forEach(d::removeObjectForKey)
    }

    fun load(): Snapshot? {
        val raw = d.stringForKey("ios_last_queue") ?: return null
        val tracks = runCatching { json.decodeFromString<List<Track>>(raw) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return null
        val songs = tracks.map { it.toSong() }
        return Snapshot(
            songs, d.integerForKey("ios_last_index").toInt().coerceIn(songs.indices),
            d.integerForKey("ios_last_position"), d.integerForKey("ios_last_duration"),
        )
    }

    /**
     * The queued row a display-swapped entry is showing instead of, by video id. Persisted
     * beside the queue so a restart does not strand an entry on a description its own
     * source can no longer take back: the restored queue shows the supplying source's
     * description (it plays from that source again), and the queued row is here for a
     * revert.
     */
    fun saveOriginal(videoId: String, original: Song) {
        val kept = loadOriginalTracks().toMutableMap()
        kept[videoId] = original.toTrack()
        d.setObject(json.encodeToString<Map<String, Track>>(kept), ORIGINALS_KEY)
    }

    /** Drops the queued row kept by [saveOriginal] once the entry shows it again. */
    fun dropOriginal(videoId: String) {
        val kept = loadOriginalTracks().toMutableMap()
        if (kept.remove(videoId) == null) return
        if (kept.isEmpty()) d.removeObjectForKey(ORIGINALS_KEY)
        else d.setObject(json.encodeToString<Map<String, Track>>(kept), ORIGINALS_KEY)
    }

    /** The queued rows kept by [saveOriginal], by the video id of the entry showing otherwise. */
    fun loadOriginals(): Map<String, Song> =
        loadOriginalTracks().mapValues { it.value.toSong() }

    private fun loadOriginalTracks(): Map<String, Track> =
        d.stringForKey(ORIGINALS_KEY)?.let {
            runCatching { json.decodeFromString<Map<String, Track>>(it) }.getOrNull()
        }.orEmpty()

    /** Drops queued-row originals for tracks no longer in the queue, so the side table cannot outgrow it. */
    private fun pruneOriginals(kept: Set<String>) {
        val originals = loadOriginalTracks()
        if (originals.isEmpty()) return
        val pruned = originals.filterKeys { it in kept }
        if (pruned.size == originals.size) return
        if (pruned.isEmpty()) d.removeObjectForKey(ORIGINALS_KEY)
        else d.setObject(json.encodeToString<Map<String, Track>>(pruned), ORIGINALS_KEY)
    }
}
