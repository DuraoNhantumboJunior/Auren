package com.duraojnr.auren.data

import android.os.Build
import android.text.Html
import android.util.Log
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// --- Modelos de Resposta Bruta ---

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
    val thumbnails: YouTubeThumbnails?,
)

data class YouTubeThumbnails(
    val high: YouTubeThumbnail?,
    val medium: YouTubeThumbnail?,
    val default: YouTubeThumbnail?,
    val maxres: YouTubeThumbnail? = null,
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
        @Query("maxResults") maxResults: Int = 20,
        @Query("videoCategoryId") videoCategoryId: String = "10", // Categoria Música
        @Query("pageToken") pageToken: String? = null,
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

    suspend fun search(
        query: String,
        apiKey: String,
        pageToken: String? = null
    ): Pair<List<YouTubeVideoResult>, String?> {
        val sanitizedQuery = query.trim()
        if (apiKey.isBlank() || sanitizedQuery.isBlank()) {
            return Pair(emptyList(), null)
        }

        return try {
            val response = api.search(
                query = sanitizedQuery,
                apiKey = apiKey,
                pageToken = pageToken
            )

            val results = response.items.mapNotNull { item ->
                val videoId = item.id?.videoId ?: return@mapNotNull null
                val snippet = item.snippet ?: return@mapNotNull null

                // Decodifica HTML (&amp;, &#39;, etc.) de forma segura para todas as versões do Android
                val decodedTitle = decodeHtmlEntities(snippet.title)

                // Prioriza thumbnails de alta resolução para o feed estilo YouTube
                val imageUrl = snippet.thumbnails?.high?.url
                    ?: snippet.thumbnails?.medium?.url
                    ?: snippet.thumbnails?.default?.url
                    ?: "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

                YouTubeVideoResult(
                    videoId = videoId,
                    title = decodedTitle,
                    channelTitle = snippet.channelTitle,
                    thumbnailUrl = imageUrl,
                )
            }

            Pair(results, response.nextPageToken)
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao buscar vídeos no YouTube: ${e.message}", e)
            Pair(emptyList(), null)
        }
    }

    /**
     * Retorna a URL de stream de áudio direta para o ExoPlayer tocar em segundo plano.
     */
    fun getAudioStreamUrl(videoId: String): String {
        return "https://pipedapi.kavin.rocks/streams/$videoId"
    }

    private fun decodeHtmlEntities(text: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
        } else {
            @Suppress("DEPRECATION")
            Html.fromHtml(text).toString()
        }
    }
}