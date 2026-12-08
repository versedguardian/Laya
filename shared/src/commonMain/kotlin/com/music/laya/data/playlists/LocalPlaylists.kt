package com.music.laya.data.playlists

import com.music.laya.data.model.BrowseType
import com.music.laya.data.model.DetailPage
import com.music.laya.data.model.ShelfItem
import com.music.laya.data.model.Song
import com.music.laya.data.model.UiState
import com.music.laya.data.model.isMatchPending
import com.music.laya.data.settings.AppSettings
import com.music.laya.data.sources.SourceRegistry
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * One entry in a local playlist: a track from any source, identified by the
 * (source, track) pair the generic source interface already uses.
 *
 * The pair is the entry's identity. The cached fields are display only — what
 * the playlist shows before anything is resolved — and are refreshed from the
 * track whenever it is added again. Nothing here knows what a track id looks
 * like for any particular source: the `src:` packing lives in
 * [SourceRegistry], and a plain id stays plain.
 */
@Serializable
data class LocalPlaylistEntry(
    /** The source config that serves this track, or null for a plain id. */
    val configId: String?,
    /** The source's own id for the track, or the plain id itself. */
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationText: String? = null,
    val artistId: String? = null,
    val albumId: String? = null,
    val isVideo: Boolean = false,
) {
    /** The track as the queue carries it — the id it was added with, rebuilt. */
    fun toSong(): Song = Song(
        videoId = configId?.let { SourceRegistry.trackKey(it, trackId) } ?: trackId,
        title = title,
        artist = artist,
        thumbnailUrl = artworkUrl,
        durationText = durationText,
        artistId = artistId,
        albumId = albumId,
        albumName = album,
        isVideo = isVideo,
    )
}

/**
 * A playlist kept on this device. Entries may come from different sources in
 * one list — each carries its own pair, and playback resolves each through
 * its own source.
 */
@Serializable
data class LocalPlaylist(
    val id: String,
    val title: String,
    val entries: List<LocalPlaylistEntry> = emptyList(),
) {
    /** The browse id the detail pages already route on. */
    val browseId: String get() = LocalPlaylists.BROWSE_ID_PREFIX + id

    /** The entries as playable rows, in list order. */
    fun toSongs(): List<Song> = entries.map { it.toSong() }

    /** The Library card for this playlist. The subtitle is the caller's: it is a localized count. */
    fun toShelfItem(subtitle: String): ShelfItem = ShelfItem(
        title = title,
        subtitle = subtitle,
        thumbnailUrl = entries.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
        videoId = null,
        browseId = browseId,
    )

    /** The detail page for this playlist, as the downloads page already builds its own. */
    fun toDetailPage(subtitle: String): DetailPage = DetailPage(
        browseId = browseId,
        title = title,
        subtitle = subtitle,
        thumbnailUrl = entries.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
        songs = UiState.Success(toSongs()),
        type = BrowseType.PLAYLIST,
    )
}

/**
 * The device's own playlists, kept as JSON in the shared preferences — the
 * same storage the settings already use, and no new database.
 *
 * This promotes the store the Spotify import already kept on Android into the
 * shared module, so every platform reads and writes the same playlists. The
 * entries are source-agnostic: anything the player can play can be added, and
 * a playlist may mix sources freely.
 */
object LocalPlaylists {

    /** Browse-id prefix for local playlists, kept from the original store. */
    const val BROWSE_ID_PREFIX = "local:playlist:"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _playlists = MutableStateFlow<List<LocalPlaylist>>(emptyList())

    /**
     * The playlists on this device. Reading it loads them from disk first,
     * so the Library and the picker never see an empty list just because
     * nothing has added a track yet this launch.
     */
    val playlists: StateFlow<List<LocalPlaylist>>
        get() {
            ensureLoaded()
            return _playlists.asStateFlow()
        }

    private var loaded = false

    /** The entry for a track, from the id the queue already carries. */
    fun entryFrom(song: Song): LocalPlaylistEntry {
        val parsed = SourceRegistry.parseTrackKey(song.videoId)
        return LocalPlaylistEntry(
            configId = parsed?.first,
            trackId = parsed?.second ?: song.videoId,
            title = song.title,
            artist = song.artist,
            album = song.albumName,
            artworkUrl = song.thumbnailUrl,
            durationText = song.durationText,
            artistId = song.artistId,
            albumId = song.albumId,
            isVideo = song.isVideo,
        )
    }

    fun getPlaylist(idOrBrowseId: String): LocalPlaylist? {
        ensureLoaded()
        val clean = idOrBrowseId.removePrefix(BROWSE_ID_PREFIX).removePrefix("VL")
        return _playlists.value.firstOrNull { it.id == clean || it.id == idOrBrowseId || it.browseId == idOrBrowseId }
    }

    /** Creates an empty playlist and returns it. */
    fun create(title: String): LocalPlaylist {
        ensureLoaded()
        val playlist = LocalPlaylist(id = Uuid.random().toString(), title = title.trim())
        update(listOf(playlist) + _playlists.value)
        return playlist
    }

    /** Saves a whole track list as a playlist, as the import flow already did. */
    fun savePlaylist(title: String, songs: List<Song>): LocalPlaylist {
        ensureLoaded()
        val playlist = LocalPlaylist(
            id = Uuid.random().toString(),
            title = title.trim(),
            entries = songs.map(::entryFrom),
        )
        update(listOf(playlist) + _playlists.value)
        return playlist
    }

    /**
     * Adds one track. False when it is already in the list, or when it is a
     * row still waiting on its match — a pending row has no audio to play.
     */
    fun addSong(playlistId: String, song: Song): Boolean {
        if (song.isMatchPending) return false
        ensureLoaded()
        val playlist = getPlaylist(playlistId) ?: return false
        val entry = entryFrom(song)
        if (playlist.entries.any { it.configId == entry.configId && it.trackId == entry.trackId }) return false
        update(_playlists.value.map { if (it.id == playlist.id) it.copy(entries = it.entries + entry) else it })
        return true
    }

    /** Removes one track, matched by the id it was added with. */
    fun removeSong(playlistId: String, videoId: String) {
        ensureLoaded()
        val playlist = getPlaylist(playlistId) ?: return
        val entry = entryFrom(Song(videoId = videoId, title = "", artist = "", thumbnailUrl = null))
        update(
            _playlists.value.map {
                if (it.id == playlist.id) {
                    it.copy(entries = it.entries.filterNot { e -> e.configId == entry.configId && e.trackId == entry.trackId })
                } else it
            },
        )
    }

    fun rename(id: String, title: String) {
        ensureLoaded()
        val clean = title.trim()
        if (clean.isEmpty()) return
        update(_playlists.value.map { if (it.id == cleanId(id) || it.browseId == id) it.copy(title = clean) else it })
    }

    fun delete(id: String) {
        ensureLoaded()
        update(_playlists.value.filterNot { it.id == cleanId(id) || it.browseId == id || it.id == id })
    }

    /**
     * One-time import of the playlists the Android-only store kept, in its
     * own JSON shape. Ids are kept as stored, so pages and records that
     * already cite them keep working. Running it twice adds nothing.
     */
    fun importLegacyJson(raw: String) {
        ensureLoaded()
        val imported = runCatching {
            json.decodeFromString(ListSerializer(LegacyPlaylist.serializer()), raw)
        }.getOrNull() ?: return
        val existing = _playlists.value.map { it.id }.toSet()
        val fresh = imported.filter { it.id !in existing }.map { legacy ->
            LocalPlaylist(
                id = legacy.id,
                title = legacy.title,
                entries = legacy.songs.map { entryFrom(it.toSong()) },
            )
        }
        if (fresh.isNotEmpty()) update(_playlists.value + fresh)
    }

    private fun cleanId(id: String) = id.removePrefix(BROWSE_ID_PREFIX).removePrefix("VL")

    private fun update(next: List<LocalPlaylist>) {
        _playlists.value = next
        persist()
    }

    private fun ensureLoaded() {
        if (loaded) return
        // Not ready yet: the settings have not been read, so the saved
        // value is not there to load. Leave `loaded` clear so the next
        // access retries once the settings are in.
        if (!AppSettings.isInitialized) return
        loaded = true
        val raw = AppSettings.localPlaylistsJson.value ?: return
        _playlists.value = runCatching {
            json.decodeFromString(ListSerializer(LocalPlaylist.serializer()), raw)
        }.getOrElse { emptyList() }
    }

    private fun persist() {
        if (!AppSettings.isInitialized) return
        runCatching {
            AppSettings.setLocalPlaylistsJson(json.encodeToString(ListSerializer(LocalPlaylist.serializer()), _playlists.value))
        }
    }

    /** One playlist of the previous store's JSON, for [importLegacyJson] only. */
    @Serializable
    private data class LegacyPlaylist(
        val id: String = "",
        val title: String = "",
        val songs: List<LegacySong> = emptyList(),
    )

    /** One track of the previous store's JSON, for [importLegacyJson] only. */
    @Serializable
    private data class LegacySong(
        val videoId: String = "",
        val title: String = "",
        val artist: String = "",
        val thumbnailUrl: String? = null,
        val durationText: String? = null,
        val artistId: String? = null,
        val albumId: String? = null,
        val albumName: String? = null,
        val isVideo: Boolean = false,
    ) {
        fun toSong(): Song = Song(
            videoId = videoId,
            title = title,
            artist = artist,
            thumbnailUrl = thumbnailUrl,
            durationText = durationText,
            artistId = artistId,
            albumId = albumId,
            albumName = albumName,
            isVideo = isVideo,
        )
    }
}
