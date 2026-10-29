package com.duraojnr.auren.playback

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duraojnr.auren.data.AurenDatabase
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.LocalTrackRepository
import com.duraojnr.auren.data.PlaylistEntity
import com.duraojnr.auren.data.PlaylistTrackEntity
import com.duraojnr.auren.data.matchingSearch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class CategoryFilter { ALL, ARTISTS, ALBUMS }

data class PlayerUiState(
    val allTracks: List<LocalTrack> = emptyList(),
    val queue: List<LocalTrack> = emptyList(),
    val currentTrack: LocalTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val availableOutputs: List<AudioOutput> = emptyList(),
    val selectedOutput: AudioOutput? = null,
    val connected: Boolean = false,
    val searchQuery: String = "",
    val category: CategoryFilter = CategoryFilter.ALL,
    val playlists: List<PlaylistEntity> = emptyList(),
    val selectedPlaylistId: Long? = null,
    val playlistTracks: List<LocalTrack> = emptyList(),
    val sleepTimerMinutesRemaining: Int? = null,
) {
    val visibleTracks: List<LocalTrack>
        get() = allTracks.matchingSearch(searchQuery)
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val connection = PlayerConnection(application)
    private val playlistDao = AurenDatabase.get(application).playlistDao()

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var progressTrackerJob: Job? = null
    private var lastRemovedEntry: PlaylistTrackEntity? = null

    fun loadLibrary() {
        connection.connect(
            onReady = { restored ->
                val outputs = connection.availableOutputs()
                _uiState.value = _uiState.value.copy(
                    connected = true,
                    availableOutputs = outputs,
                    selectedOutput = outputs.firstOrNull(),
                    queue = restored.queue.ifEmpty { _uiState.value.queue },
                    currentTrack = restored.queue.getOrNull(restored.currentIndex) ?: _uiState.value.currentTrack,
                    isPlaying = restored.isPlaying,
                    positionMs = restored.positionMs,
                    durationMs = restored.durationMs,
                )
            },
            onPlaybackStateChanged = { isPlaying ->
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            },
            onCurrentMediaIdChanged = { mediaId ->
                val track = _uiState.value.queue.firstOrNull { it.id.toString() == mediaId }
                if (track != null) _uiState.value = _uiState.value.copy(currentTrack = track)
            },
        )

        viewModelScope.launch {
            val tracks = LocalTrackRepository.loadTracks(getApplication())
            _uiState.value = _uiState.value.copy(allTracks = tracks)
            // Playlist aberta antes da biblioteca carregar ficaria vazia
            _uiState.value.selectedPlaylistId?.let { refreshPlaylistTracks(it) }
        }

        viewModelScope.launch {
            playlistDao.observePlaylists().collect { playlists ->
                _uiState.value = _uiState.value.copy(playlists = playlists)
            }
        }

        // Atualização de posição e duração vinculada ao ciclo de vida do ViewModel
        progressTrackerJob?.cancel()
        progressTrackerJob = viewModelScope.launch {
            while (isActive) {
                delay(500)
                if (_uiState.value.isPlaying) {
                    _uiState.value = _uiState.value.copy(
                        positionMs = connection.currentPositionMs,
                        durationMs = connection.durationMs,
                    )
                }
            }
        }
    }

    // --- reprodução ---

    /** Toca [tracks] como fila, a partir de [startIndex]. */
    fun playCollection(tracks: List<LocalTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val validIndex = startIndex.coerceIn(0, tracks.lastIndex)
        connection.playQueue(tracks, validIndex)
        _uiState.value = _uiState.value.copy(queue = tracks, currentTrack = tracks[validIndex])
    }

    fun selectTrackInCollection(collection: List<LocalTrack>, track: LocalTrack) {
        val index = collection.indexOfFirst { it.id == track.id }
        if (index >= 0) playCollection(collection, index)
    }

    fun togglePlayPause() = connection.togglePlayPause()
    fun next() = connection.skipToNext()
    fun previous() = connection.skipToPrevious()
    fun seekTo(positionMs: Long) = connection.seekTo(positionMs)

    /** Re-reads output devices, e.g. after Bluetooth permission is granted. */
    fun refreshOutputs() {
        val outputs = connection.availableOutputs()
        val selected = _uiState.value.selectedOutput?.takeIf { it in outputs } ?: outputs.firstOrNull()
        _uiState.value = _uiState.value.copy(availableOutputs = outputs, selectedOutput = selected)
    }

    fun selectOutput(output: AudioOutput) {
        connection.selectOutput(output)
        _uiState.value = _uiState.value.copy(selectedOutput = output)
    }

    // --- pesquisa e categorias ---

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun setCategory(category: CategoryFilter) {
        _uiState.value = _uiState.value.copy(category = category)
    }

    // --- playlists ---

    fun createPlaylist(name: String) {
        viewModelScope.launch { playlistDao.insertPlaylist(PlaylistEntity(name = name)) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistDao.deletePlaylist(playlistId)
            playlistDao.clearPlaylistTracks(playlistId)
            if (_uiState.value.selectedPlaylistId == playlistId) closePlaylist()
        }
    }

    fun openPlaylist(playlistId: Long) {
        _uiState.value = _uiState.value.copy(selectedPlaylistId = playlistId)
        refreshPlaylistTracks(playlistId)
    }

    fun closePlaylist() {
        _uiState.value = _uiState.value.copy(selectedPlaylistId = null, playlistTracks = emptyList())
    }

    fun addTracksToPlaylist(playlistId: Long, tracks: List<LocalTrack>) {
        viewModelScope.launch {
            tracks.forEach { track ->
                val position = playlistDao.nextPosition(playlistId)
                playlistDao.addTrackToPlaylist(PlaylistTrackEntity(playlistId, track.id, position))
            }
            refreshPlaylistTracks(playlistId)
        }
    }

    fun removeFromPlaylist(playlistId: Long, track: LocalTrack) {
        viewModelScope.launch {
            val position = playlistDao.positionOf(playlistId, track.id) ?: return@launch
            playlistDao.removeTrackFromPlaylist(playlistId, track.id)
            lastRemovedEntry = PlaylistTrackEntity(playlistId, track.id, position)
            refreshPlaylistTracks(playlistId)
        }
    }

    /** Puts the last removed track back in its original position. */
    fun undoRemoveFromPlaylist() {
        val entry = lastRemovedEntry ?: return
        lastRemovedEntry = null
        viewModelScope.launch {
            playlistDao.addTrackToPlaylist(entry)
            refreshPlaylistTracks(entry.playlistId)
        }
    }

    private fun refreshPlaylistTracks(playlistId: Long) {
        viewModelScope.launch {
            val ids = playlistDao.getTrackIds(playlistId)
            val tracksById = _uiState.value.allTracks.associateBy { it.id }
            val tracks = ids.mapNotNull { tracksById[it] }
            _uiState.value = _uiState.value.copy(playlistTracks = tracks)
        }
    }

    // --- temporizador ---

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _uiState.value = _uiState.value.copy(sleepTimerMinutesRemaining = minutes)
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0 && isActive) {
                delay(60_000)
                remaining--
                _uiState.value = _uiState.value.copy(sleepTimerMinutesRemaining = remaining)
            }
            if (connection.isPlaying) connection.togglePlayPause()
            _uiState.value = _uiState.value.copy(sleepTimerMinutesRemaining = null)
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _uiState.value = _uiState.value.copy(sleepTimerMinutesRemaining = null)
    }

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
        progressTrackerJob?.cancel()
        connection.release()
    }
}