package com.duraojnr.auren.playback

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duraojnr.auren.data.LocalTrack
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Everything about what's playing right now — nothing about the library or playlists. */
data class PlaybackUiState(
    val queue: List<LocalTrack> = emptyList(),
    val currentTrack: LocalTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val availableOutputs: List<AudioOutput> = emptyList(),
    val selectedOutput: AudioOutput? = null,
    val connected: Boolean = false,
    val sleepTimerMinutesRemaining: Int? = null,
)

class PlaybackViewModel(application: Application) : AndroidViewModel(application) {

    private val connection = PlayerConnection(application)

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var progressTrackerJob: Job? = null

    init {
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

        // Atualização de posição e duração vinculada ao ciclo de vida do ViewModel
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
    fun play(tracks: List<LocalTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val validIndex = startIndex.coerceIn(0, tracks.lastIndex)
        connection.playQueue(tracks, validIndex)
        _uiState.value = _uiState.value.copy(queue = tracks, currentTrack = tracks[validIndex])
    }

    /** Plays [collection] starting at [track] — what tapping a song in any list does. */
    fun play(collection: List<LocalTrack>, track: LocalTrack) {
        val index = collection.indexOfFirst { it.id == track.id }
        if (index >= 0) play(collection, index)
    }

    fun shuffle(tracks: List<LocalTrack>) = play(tracks.shuffled())

    /** Inserts [track] right after the current one. */
    fun playNext(track: LocalTrack) {
        val state = _uiState.value
        if (state.queue.isEmpty()) {
            play(listOf(track))
            return
        }
        val insertAt = (state.queue.indexOfFirst { it.id == state.currentTrack?.id } + 1).coerceIn(0, state.queue.size)
        connection.insert(track, insertAt)
        _uiState.value = state.copy(queue = state.queue.toMutableList().apply { add(insertAt, track) })
    }

    fun togglePlayPause() = connection.togglePlayPause()
    fun next() = connection.skipToNext()
    fun previous() = connection.skipToPrevious()

    fun seekTo(positionMs: Long) {
        connection.seekTo(positionMs)
        _uiState.value = _uiState.value.copy(positionMs = positionMs)
    }

    // --- saída de áudio ---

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
