package com.duraojnr.auren.feature.discover

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duraojnr.auren.BuildConfig
import com.duraojnr.auren.data.YouTubePage
import com.duraojnr.auren.data.YouTubeRepository
import com.duraojnr.auren.data.YouTubeVideoResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/** YouTube results for the Search tab — kept apart from the Discover feed. */
data class YouTubeSearchState(
    val query: String = "",
    val results: List<YouTubeVideoResult> = emptyList(),
    val isLoading: Boolean = false,
    val error: Boolean = false,
)

/** What the feed is showing: trending music, a genre chip, or a typed search. */
sealed interface FeedSource {
    data object Trending : FeedSource
    data class Search(val query: String, val fromChip: Boolean) : FeedSource
}

data class DiscoverUiState(
    val source: FeedSource = FeedSource.Trending,
    val results: List<YouTubeVideoResult> = emptyList(),
    val nextPageToken: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadError: Boolean = false,
    val queue: List<YouTubeVideoResult> = emptyList(),
    val currentIndex: Int = -1,
    val playbackError: Boolean = false,
    val missingApiKey: Boolean = BuildConfig.YOUTUBE_API_KEY.isBlank(),
) {
    val selectedVideoId: String? get() = queue.getOrNull(currentIndex)?.videoId
    val currentVideo: YouTubeVideoResult? get() = queue.getOrNull(currentIndex)
    /** Videos after the current one, shown as "Up next" on the watch page. */
    val upNext: List<YouTubeVideoResult> get() = if (currentIndex >= 0) queue.drop(currentIndex + 1) else emptyList()
}

class DiscoverViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private val apiKey get() = BuildConfig.YOUTUBE_API_KEY
    private val regionCode = Locale.getDefault().country

    init {
        // Como a página inicial do YouTube: o feed nunca abre vazio
        load(FeedSource.Trending)
    }

    /** Chip tapped: null = trending, otherwise a genre used as a search term. */
    fun selectChip(genre: String?) {
        load(if (genre == null) FeedSource.Trending else FeedSource.Search(genre, fromChip = true))
    }

    fun retry() = load(_uiState.value.source)

    private fun load(source: FeedSource) {
        if (_uiState.value.missingApiKey) return
        loadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            source = source,
            results = emptyList(),
            nextPageToken = null,
            isLoading = true,
            isLoadingMore = false,
            loadError = false,
        )
        loadJob = viewModelScope.launch {
            val page = fetch(source, pageToken = null)
            _uiState.value = _uiState.value.copy(
                results = page?.videos.orEmpty(),
                nextPageToken = page?.nextPageToken,
                isLoading = false,
                loadError = page == null,
            )
        }
    }

    /** Infinite scroll: called when the user nears the end of the feed. */
    fun loadMore() {
        val state = _uiState.value
        val token = state.nextPageToken ?: return
        if (state.isLoading || state.isLoadingMore) return
        _uiState.value = state.copy(isLoadingMore = true)
        loadJob = viewModelScope.launch {
            val page = fetch(state.source, token)
            val current = _uiState.value
            val known = current.results.map { it.videoId }.toSet()
            _uiState.value = current.copy(
                results = current.results + page?.videos.orEmpty().filter { it.videoId !in known },
                nextPageToken = page?.nextPageToken,
                isLoadingMore = false,
            )
        }
    }

    private suspend fun fetch(source: FeedSource, pageToken: String?): YouTubePage? = try {
        when (source) {
            FeedSource.Trending -> YouTubeRepository.trendingMusic(apiKey, regionCode, pageToken)
            is FeedSource.Search -> YouTubeRepository.search(source.query, apiKey, pageToken)
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Erro ao carregar vídeos: ${e.message}", e)
        null
    }

    // --- Pesquisa no YouTube (aba Pesquisa) — estado separado do feed do Descobrir ---

    private val _search = MutableStateFlow(YouTubeSearchState())
    val search: StateFlow<YouTubeSearchState> = _search.asStateFlow()
    private var searchJob: Job? = null

    fun searchYouTube(query: String) {
        val q = query.trim()
        if (q.isBlank() || _uiState.value.missingApiKey || q == _search.value.query) return
        searchJob?.cancel()
        _search.value = YouTubeSearchState(query = q, isLoading = true)
        searchJob = viewModelScope.launch {
            val page = try {
                YouTubeRepository.search(q, apiKey)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Erro na pesquisa: ${e.message}", e)
                null
            }
            _search.value = _search.value.copy(results = page?.videos.orEmpty(), isLoading = false, error = page == null)
        }
    }

    /** Toca [videos] como fila, a partir de [startIndex] — usado ao tocar num resultado. */
    fun playCollection(videos: List<YouTubeVideoResult>, startIndex: Int) {
        if (videos.isEmpty()) return
        _uiState.value = _uiState.value.copy(
            queue = videos,
            currentIndex = startIndex.coerceIn(0, videos.lastIndex),
            playbackError = false,
        )
    }

    /** Plays a video from the current queue (e.g. tapped in "Up next"). */
    fun playFromQueue(video: YouTubeVideoResult) {
        val index = _uiState.value.queue.indexOfFirst { it.videoId == video.videoId }
        if (index >= 0) {
            _uiState.value = _uiState.value.copy(currentIndex = index, playbackError = false)
        }
    }

    fun next() {
        val state = _uiState.value
        if (state.currentIndex < state.queue.lastIndex) {
            _uiState.value = state.copy(currentIndex = state.currentIndex + 1, playbackError = false)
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
    }

    fun setPlaybackError() {
        _uiState.value = _uiState.value.copy(playbackError = true)
    }

    private companion object {
        const val TAG = "DiscoverViewModel"
    }
}
