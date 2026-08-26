package com.duraojnr.auren.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class PlaylistRepository(context: Context) {
    private val dao = AurenDatabase.get(context).playlistDao()

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()

    suspend fun createPlaylist(name: String) {
        dao.insertPlaylist(PlaylistEntity(name = name))
    }

    suspend fun addTrack(playlistId: Long, trackId: Long) {
        val nextPos = dao.nextPosition(playlistId)
        dao.addTrackToPlaylist(PlaylistTrackEntity(playlistId, trackId, nextPos))
    }
}
