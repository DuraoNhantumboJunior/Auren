package com.duraojnr.auren.feature.playlists

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.PlaylistEntity
import com.duraojnr.auren.data.PlaylistRepository
import com.duraojnr.auren.data.PlaylistTrackEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlaylistRepository(application)
    private var lastRemoved: PlaylistTrackEntity? = null

    val playlists: StateFlow<List<PlaylistEntity>> =
        repository.observePlaylists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trackCounts: StateFlow<Map<Long, Int>> =
        repository.observeTrackCounts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** A playlist's tracks in saved order; updates by itself when tracks are added or removed. */
    fun tracks(playlistId: Long): Flow<List<LocalTrack>> = repository.observeTracks(playlistId)

    fun create(name: String, thenAdd: List<LocalTrack> = emptyList()) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (thenAdd.isNotEmpty()) repository.addTracks(id, thenAdd)
        }
    }

    fun delete(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun add(playlistId: Long, tracks: List<LocalTrack>) {
        viewModelScope.launch { repository.addTracks(playlistId, tracks) }
    }

    fun remove(playlistId: Long, track: LocalTrack) {
        viewModelScope.launch { lastRemoved = repository.removeTrack(playlistId, track.id) }
    }

    /** Puts the last removed track back in its original position. */
    fun undoRemove() {
        val entry = lastRemoved ?: return
        lastRemoved = null
        viewModelScope.launch { repository.restore(entry) }
    }
}
