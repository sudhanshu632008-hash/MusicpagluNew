package com.sudhanshu.musicpaglu.data.spotify

import com.sudhanshu.musicpaglu.data.playcount.SpotifyPlayCounts
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The Spotify requests of [SpotifyPlayCounts], sent the way the web player
 * sends them, with the signed-in session of [SpotifyLibrary]. The three page
 * queries and their variables were read off the web player on 2026-12-03.
 */
object SpotifyPlayCountsApi : SpotifyPlayCounts.Api {

    /** Makes this the sender of [SpotifyPlayCounts]. Safe to call again. */
    fun install() {
        if (SpotifyPlayCounts.api == null) SpotifyPlayCounts.api = this
    }

    override suspend fun artists(query: String): List<SpotifyPlayCounts.Hit> =
        SpotifyLibrary.search(query, limit = 10).artists.map { SpotifyPlayCounts.Hit(it.id, it.name) }

    override suspend fun albums(query: String): List<SpotifyPlayCounts.Hit> =
        SpotifyLibrary.search(query, limit = 10).albums.map { SpotifyPlayCounts.Hit(it.id, it.name, it.artist) }

    override suspend fun tracks(query: String): List<SpotifyPlayCounts.Hit> =
        SpotifyLibrary.search(query, limit = 10).tracks.map { SpotifyPlayCounts.Hit(it.id, it.title, it.artist) }

    override suspend fun artistOverview(artistId: String): JsonObject = SpotifyLibrary.query(
        SpotifyQueryHashes.ARTIST_OVERVIEW,
        buildJsonObject {
            put("uri", "spotify:artist:$artistId")
            put("locale", "")
            put("preReleaseV2", false)
            put("includeMusicVideoPreviews", false)
        },
    )

    override suspend fun album(albumId: String, offset: Int): JsonObject = SpotifyLibrary.query(
        SpotifyQueryHashes.GET_ALBUM,
        buildJsonObject {
            put("uri", "spotify:album:$albumId")
            put("locale", "")
            put("offset", offset)
            put("limit", SpotifyPlayCounts.ALBUM_PAGE)
        },
    )

    override suspend fun track(trackId: String): JsonObject = SpotifyLibrary.query(
        SpotifyQueryHashes.GET_TRACK,
        buildJsonObject {
            put("uri", "spotify:track:$trackId")
            put("includeMusicVideoPreviews", false)
            put("includeVideoAssociationItems", true)
        },
    )
}
