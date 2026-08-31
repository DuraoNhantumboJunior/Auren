package com.duraojnr.auren.data

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * Converte o modelo de resultado do YouTube para um MediaItem compatível com o ExoPlayer / Media3.
 * Isto permite que a faixa apareça na barra de notificações e continue a tocar com a tela desligada.
 */
fun YouTubeVideoResult.toMediaItem(streamUrl: String): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(channelTitle)
        .setArtworkUri(thumbnailUrl.toUri())
        .build()

    return MediaItem.Builder()
        .setMediaId(videoId)
        .setUri(streamUrl.toUri())
        .setMediaMetadata(metadata)
        .build()
}