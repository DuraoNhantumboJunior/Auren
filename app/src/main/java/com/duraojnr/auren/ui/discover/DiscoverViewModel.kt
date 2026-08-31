package com.duraojnr.auren.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duraojnr.auren.BuildConfig
import com.duraojnr.auren.data.YouTubeRepository
import com.duraojnr.auren.data.YouTubeVideoResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DiscoverUiState(
    val query: String = "",
    val results: List<YouTubeVideoResult> = emptyList(),
    val isLoading: Boolean = false,
    val queue: List<YouTubeVideoResult> = emptyList(),
    val currentIndex: Int = -1,
    val playbackError: Boolean = false,
    val missingApiKey: Boolean = BuildConfig.YOUTUBE_API_KEY.isBlank(),
) {
    val selectedVideoId: String? get() = queue.getOrNull(currentIndex)?.videoId
    val currentVideo: YouTubeVideoResult? get() = queue.getOrNull(currentIndex)
}

class DiscoverViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    fun setQuery(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
    }

    fun search() {
        val query = _uiState.value.query
        if (query.isBlank() || _uiState.value.missingApiKey) return

        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val (results, _) = YouTubeRepository.search(query, BuildConfig.YOUTUBE_API_KEY)
            _uiState.value = _uiState.value.copy(results = results, isLoading = false)
        }
    }

    /** Toca [videos] como fila, a partir de [startIndex] — usado por "tocar tudo" e ao tocar num resultado. */
    fun playCollection(videos: List<YouTubeVideoResult>, startIndex: Int) {
        if (videos.isEmpty()) return
        _uiState.value = _uiState.value.copy(
            queue = videos,
            currentIndex = startIndex.coerceIn(0, videos.lastIndex),
            playbackError = false,
        )
        VideoPlaybackState.isActive.value = true
    }

    fun next() {
        val state = _uiState.value
        if (state.currentIndex < state.queue.lastIndex) {
            _uiState.value = state.copy(currentIndex = state.currentIndex + 1, playbackError = false)
        }
    }

    fun previous() {
        val state = _uiState.value
        if (state.currentIndex > 0) {
            _uiState.value = state.copy(currentIndex = state.currentIndex - 1, playbackError = false)
        }
    }

    /** Chamado quando o vídeo atual chega ao fim — avança automaticamente para o seguinte da fila. */
    fun onVideoEnded() {
        val state = _uiState.value
        if (state.currentIndex < state.queue.lastIndex) {
            next()
        } else {
            closeVideo()
        }
    }

    fun closeVideo() {
        _uiState.value = _uiState.value.copy(queue = emptyList(), currentIndex = -1, playbackError = false)
        VideoPlaybackState.isActive.value = false
    }

    fun setPlaybackError() {
        _uiState.value = _uiState.value.copy(playbackError = true)
        VideoPlaybackState.isActive.value = false
    }

    override fun onCleared() {
        VideoPlaybackState.isActive.value = false
    }
}