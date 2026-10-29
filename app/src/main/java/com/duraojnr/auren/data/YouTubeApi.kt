package com.duraojnr.auren.data

import android.text.Html
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.Duration
import java.time.Instant

// --- Modelos de Resposta Bruta ---
// Campos novos são nullable: o Gson não respeita valores por omissão do Kotlin.

data class YouTubeSearchResponse(
    val items: List<YouTubeSearchItem> = emptyList(),
    val nextPageToken: String? = null
)

data class YouTubeSearchItem(
    val id: YouTubeVideoId?,
    val snippet: YouTubeSnippet?
)

data class YouTubeVideoId(val videoId: String?)

data class YouTubeSnippet(
    val title: String,
    val channelTitle: String,
    val channelId: String?,
    val publishedAt: String?,
    val thumbnails: YouTubeThumbnails?,
)

data class YouTubeThumbnails(
    val high: YouTubeThumbnail?,
    val medium: YouTubeThumbnail?,
    val default: YouTubeThumbnail?,
    val maxres: YouTubeThumbnail? = null,
)

data class YouTubeThumbnail(val url: String)

data class YouTubeVideosResponse(
    val items: List<YouTubeVideoItem>?,
    val nextPageToken: String?,
)

data class YouTubeVideoItem(
    val id: String?,
    val snippet: YouTubeSnippet?,
    val contentDetails: YouTubeContentDetails?,
    val statistics: YouTubeStatistics?,
)

data class YouTubeContentDetails(val duration: String?)

data class YouTubeStatistics(val viewCount: String?)

data class YouTubeChannelsResponse(val items: List<YouTubeChannelItem>?)

data class YouTubeChannelItem(val id: String?, val snippet: YouTubeChannelSnippet?)

data class YouTubeChannelSnippet(val thumbnails: YouTubeThumbnails?)

// --- Modelo de Domínio / UI ---

data class YouTubeVideoResult(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val channelId: String? = null,
    val channelAvatarUrl: String? = null,
    /** Duração já formatada ("4:13", "1:02:03"); null se desconhecida. */
    val durationText: String? = null,
    val viewCount: Long? = null,
    val publishedAt: Instant? = null,
)

/** Uma página de resultados e o token para pedir a seguinte. */
data class YouTubePage(val videos: List<YouTubeVideoResult>, val nextPageToken: String?)

// --- Interface Retrofit ---

interface YouTubeApi {
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("key") apiKey: String,
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 20,
        @Query("videoCategoryId") videoCategoryId: String = "10", // Categoria Música
        @Query("pageToken") pageToken: String? = null,
    ): YouTubeSearchResponse

    @GET("videos")
    suspend fun videos(
        @Query("key") apiKey: String,
        @Query("part") part: String = "snippet,contentDetails,statistics",
        @Query("id") ids: String? = null,
        @Query("chart") chart: String? = null,
        @Query("regionCode") regionCode: String? = null,
        @Query("videoCategoryId") videoCategoryId: String? = null,
        @Query("maxResults") maxResults: Int = 20,
        @Query("pageToken") pageToken: String? = null,
    ): YouTubeVideosResponse

    @GET("channels")
    suspend fun channels(
        @Query("id") ids: String,
        @Query("key") apiKey: String,
        @Query("part") part: String = "snippet",
        @Query("maxResults") maxResults: Int = 50,
    ): YouTubeChannelsResponse
}

// --- Repositório ---

/**
 * Pesquisa e listagem via YouTube Data API. Os vídeos são sempre tocados no
 * player oficial (ver YouTubeVideoPlayer) — este repositório só fornece
 * metadados. Os métodos lançam exceção em caso de falha de rede/API para
 * que a UI possa mostrar um erro e permitir tentar de novo.
 */
object YouTubeRepository {

    private val api: YouTubeApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/youtube/v3/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(YouTubeApi::class.java)
    }

    /** Pesquisa (100 unidades de quota) + detalhes e avatares (1 unidade cada). */
    suspend fun search(query: String, apiKey: String, pageToken: String? = null): YouTubePage {
        val sanitizedQuery = query.trim()
        if (apiKey.isBlank() || sanitizedQuery.isBlank()) return YouTubePage(emptyList(), null)

        val response = api.search(query = sanitizedQuery, apiKey = apiKey, pageToken = pageToken)
        val ids = response.items.mapNotNull { it.id?.videoId }
        if (ids.isEmpty()) return YouTubePage(emptyList(), response.nextPageToken)

        // A pesquisa não traz duração nem visualizações: pedimos os detalhes e mantemos a ordem original
        val details = api.videos(apiKey = apiKey, ids = ids.joinToString(","), maxResults = ids.size)
            .items.orEmpty().mapNotNull { it.toResult() }.associateBy { it.videoId }
        val videos = ids.mapNotNull { details[it] }
        return YouTubePage(withChannelAvatars(videos, apiKey), response.nextPageToken)
    }

    /** Música em alta na região do dispositivo (1 unidade de quota). */
    suspend fun trendingMusic(apiKey: String, regionCode: String?, pageToken: String? = null): YouTubePage {
        if (apiKey.isBlank()) return YouTubePage(emptyList(), null)
        val response = api.videos(
            apiKey = apiKey,
            chart = "mostPopular",
            regionCode = regionCode?.takeIf { it.length == 2 },
            videoCategoryId = "10",
            pageToken = pageToken,
        )
        val videos = response.items.orEmpty().mapNotNull { it.toResult() }
        return YouTubePage(withChannelAvatars(videos, apiKey), response.nextPageToken)
    }

    private suspend fun withChannelAvatars(videos: List<YouTubeVideoResult>, apiKey: String): List<YouTubeVideoResult> {
        val channelIds = videos.mapNotNull { it.channelId }.distinct()
        if (channelIds.isEmpty()) return videos
        // Avatares são decorativos: se falharem, mostramos a inicial do canal
        val avatars = runCatching {
            api.channels(ids = channelIds.take(50).joinToString(","), apiKey = apiKey)
                .items.orEmpty()
                .mapNotNull { item ->
                    val url = item.snippet?.thumbnails?.let { it.default ?: it.medium }?.url
                    if (item.id != null && url != null) item.id to url else null
                }
                .toMap()
        }.getOrDefault(emptyMap())
        return videos.map { it.copy(channelAvatarUrl = avatars[it.channelId]) }
    }

    private fun YouTubeVideoItem.toResult(): YouTubeVideoResult? {
        val videoId = id ?: return null
        val snippet = snippet ?: return null
        return YouTubeVideoResult(
            videoId = videoId,
            title = decodeHtmlEntities(snippet.title),
            channelTitle = snippet.channelTitle,
            thumbnailUrl = snippet.thumbnails?.let { it.high ?: it.medium ?: it.default }?.url
                ?: "https://img.youtube.com/vi/$videoId/hqdefault.jpg",
            channelId = snippet.channelId,
            durationText = contentDetails?.duration?.let(::formatIsoDuration),
            viewCount = statistics?.viewCount?.toLongOrNull(),
            publishedAt = snippet.publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
        )
    }

    /** "PT1H2M3S" → "1:02:03", "PT4M13S" → "4:13". Diretos ("P0D") devolvem null. */
    private fun formatIsoDuration(iso: String): String? {
        val seconds = runCatching { Duration.parse(iso).seconds }.getOrNull() ?: return null
        if (seconds <= 0) return null
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    private fun decodeHtmlEntities(text: String): String =
        Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
}
