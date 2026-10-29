package com.duraojnr.auren.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Playlists stored in Room, joined with the device's tracks from [TrackLibrary]. */
class PlaylistRepository(context: Context) {
    private val dao = AurenDatabase.get(context).playlistDao()

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()

    fun observeTrackCounts(): Flow<Map<Long, Int>> =
        dao.observeTrackCounts().map { counts -> counts.associate { it.playlistId to it.count } }

    /** A playlist's tracks in their saved order; tracks no longer on the device are skipped. */
    fun observeTracks(playlistId: Long): Flow<List<LocalTrack>> =
        combine(dao.observeTrackIds(playlistId), TrackLibrary.tracks) { ids, all ->
            val byId = all.associateBy { it.id }
            ids.mapNotNull { byId[it] }
        }

    suspend fun createPlaylist(name: String): Long = dao.insertPlaylist(PlaylistEntity(name = name))

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
        dao.clearPlaylistTracks(playlistId)
    }

    /** Appends [tracks] that aren't in the playlist yet. */
    suspend fun addTracks(playlistId: Long, tracks: List<LocalTrack>) {
        val existing = dao.getTrackIds(playlistId).toSet()
        tracks.filter { it.id !in existing }.forEach { track ->
            dao.addTrackToPlaylist(PlaylistTrackEntity(playlistId, track.id, dao.nextPosition(playlistId)))
        }
    }

    /** Removes a track and returns what's needed to put it back exactly where it was. */
    suspend fun removeTrack(playlistId: Long, trackId: Long): PlaylistTrackEntity? {
        val position = dao.positionOf(playlistId, trackId) ?: return null
        dao.removeTrackFromPlaylist(playlistId, trackId)
        return PlaylistTrackEntity(playlistId, trackId, position)
    }

    suspend fun restore(entry: PlaylistTrackEntity) = dao.addTrackToPlaylist(entry)
}
