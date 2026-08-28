package com.duraojnr.auren.data

import android.text.Html
import android.util.Log
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// --- Modelos de Resposta Bruta ---

data class YouTubeSearchResponse(val items: List<YouTubeSearchItem> = emptyList())
data class YouTubeSearchItem(val id: YouTubeVideoId?, val snippet: YouTubeSnippet?)
data class YouTubeVideoId(val videoId: String?)
data class YouTubeSnippet(
    val title: String,
    val channelTitle: String,
    val thumbnails: YouTubeThumbnails?,
)
data class YouTubeThumbnails(
    val high: YouTubeThumbnail?,
    val medium: YouTubeThumbnail?,
    val default: YouTubeThumbnail?,
)
data class YouTubeThumbnail(val url: String)

// --- Modelo de Domínio / UI ---

data class YouTubeVideoResult(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
)

// --- Interface Retrofit ---

interface YouTubeApi {
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("key") apiKey: String,
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 15,
        @Query("videoCategoryId") videoCategoryId: String = "10", // Música
    ): YouTubeSearchResponse
}

// --- Repositório ---

object YouTubeRepository {
    private const val TAG = "YouTubeRepository"

    private val api: YouTubeApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/youtube/v3/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(YouTubeApi::class.java)
    }

    suspend fun search(query: String, apiKey: String): List<YouTubeVideoResult> {
        if (apiKey.isBlank() || query.isBlank()) return emptyList()

        return try {
            val response = api.search(query = query, apiKey = apiKey)
            response.items.mapNotNull { item ->
                val videoId = item.id?.videoId ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null

                // Trata entidades HTML no título (ex: &amp; -> &)
                val decodedTitle = Html.fromHtml(snippet.title, Html.FROM_HTML_MODE_LEGACY).toString()

                // Fallback de thumbnail: Medium -> High -> Default -> ""
                val imageUrl = snippet.thumbnails?.medium?.url
                    ?: snippet.thumbnails?.high?.url
                    ?: snippet.thumbnails?.default?.url
                    ?: ""

                YouTubeVideoResult(
                    videoId = videoId,
                    title = decodedTitle,
                    channelTitle = snippet.channelTitle,
                    thumbnailUrl = imageUrl,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao buscar vídeos no YouTube: ${e.message}", e)
            emptyList()
        }
    }
}