package com.duraojnr.auren.feature.discover

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * Embeds the OFFICIAL YouTube player (IFrame Player API wrapped in a
 * WebView) — the video is always rendered, never hidden or replaced by
 * audio-only playback, per YouTube's Terms of Service.
 *
 * Recreates the underlying player (via `key(videoId)`) whenever a
 * different video is selected. Some videos have embedding disabled by
 * their owner/label — that's normal YouTube behaviour, not a bug — so
 * [onError] lets the caller show a friendly message instead of a silent
 * blank player.
 */
@Composable
fun YouTubeVideoPlayer(
    videoId: String,
    modifier: Modifier = Modifier,
    onError: (PlayerConstants.PlayerError) -> Unit = {},
    onEnded: () -> Unit = {},
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    key(videoId) {
        AndroidView(
            modifier = modifier.fillMaxWidth().aspectRatio(16f / 9f),
            factory = { context ->
                YouTubePlayerView(context).also { view ->
                    lifecycleOwner.lifecycle.addObserver(view)
                    view.addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                        override fun onReady(youTubePlayer: YouTubePlayer) {
                            youTubePlayer.loadVideo(videoId, 0f)
                        }
                        override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                            onError(error)
                        }
                        override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                            if (state == PlayerConstants.PlayerState.ENDED) onEnded()
                        }
                    })
                }
            },
        )
    }
}