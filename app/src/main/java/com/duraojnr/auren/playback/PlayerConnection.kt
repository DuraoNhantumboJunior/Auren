package com.duraojnr.auren.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.google.common.util.concurrent.MoreExecutors

enum class OutputKind { SPEAKER, BLUETOOTH, WIRED_HEADSET }

data class AudioOutput(val kind: OutputKind, val label: String, val deviceInfo: AudioDeviceInfo?)

/** Restored session state, read back from an already-running PlaybackService on (re)connect. */
data class RestoredSession(
    val queue: List<LocalTrack>,
    val currentIndex: Int,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
)

private fun LocalTrack.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setUri(contentUri)
        .setMediaId(id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).build(),
        )
        .build()

/** Rebuilds a LocalTrack purely from what the session already knows — used so
 *  the queue/current track survive the app process being recreated while
 *  PlaybackService keeps running in the background. */
private fun MediaItem.toLocalTrackOrNull(): LocalTrack? {
    val id = mediaId.toLongOrNull() ?: return null
    val uri = localConfiguration?.uri ?: return null
    return LocalTrack(
        id = id,
        title = mediaMetadata.title?.toString() ?: "",
        artist = mediaMetadata.artist?.toString() ?: "",
        album = mediaMetadata.albumTitle?.toString() ?: "",
        durationMs = 0L,
        contentUri = uri,
    )
}

/**
 * The app's connection to PlaybackService. Everyday controls (play,
 * pause, load a queue) go through a MediaController, which keeps the
 * UI in sync with whatever is happening in the notification/lock screen
 * too. Output-device selection is the one exception — see selectOutput().
 */
class PlayerConnection(private val context: Context) {

    private var controller: MediaController? = null

    fun connect(
        onReady: (restored: RestoredSession) -> Unit,
        onPlaybackStateChanged: (isPlaying: Boolean) -> Unit,
        onCurrentMediaIdChanged: (mediaId: String?) -> Unit,
    ) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val c = future.get()
            controller = c
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    onPlaybackStateChanged(isPlaying)
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    onCurrentMediaIdChanged(mediaItem?.mediaId)
                }
            })
            // Rebuild whatever is ALREADY playing in the service — this is what makes
            // the mini-player/Now Playing screen survive returning to the app.
            val queue = (0 until c.mediaItemCount).mapNotNull { c.getMediaItemAt(it).toLocalTrackOrNull() }
            onReady(
                RestoredSession(
                    queue = queue,
                    currentIndex = c.currentMediaItemIndex,
                    isPlaying = c.isPlaying,
                    positionMs = c.currentPosition,
                    durationMs = c.duration.takeIf { it > 0 } ?: 0L,
                ),
            )
        }, MoreExecutors.directExecutor())
    }

    /** Plays [tracks] as a queue, starting at [startIndex] — this is what powers "play all". */
    fun playQueue(tracks: List<LocalTrack>, startIndex: Int) {
        controller?.apply {
            setMediaItems(tracks.map { it.toMediaItem() }, startIndex.coerceIn(0, tracks.lastIndex), 0L)
            prepare()
            play()
        }
    }

    /** Inserts [track] into the current queue at [index] without interrupting playback. */
    fun insert(track: LocalTrack, index: Int) {
        controller?.addMediaItem(index, track.toMediaItem())
    }

    fun togglePlayPause() {
        controller?.apply { if (isPlaying) pause() else play() }
    }

    fun skipToNext() = controller?.seekToNextMediaItem()
    fun skipToPrevious() = controller?.seekToPreviousMediaItem()
    fun seekTo(positionMs: Long) = controller?.seekTo(positionMs)

    val isPlaying: Boolean get() = controller?.isPlaying ?: false
    val currentPositionMs: Long get() = controller?.currentPosition ?: 0L
    val durationMs: Long get() = controller?.duration?.takeIf { it > 0 } ?: 0L

    fun availableOutputs(): List<AudioOutput> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        val outputs = mutableListOf(
            AudioOutput(OutputKind.SPEAKER, context.getString(R.string.output_speaker), null),
        )
        devices.forEach { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO ->
                    outputs += AudioOutput(OutputKind.BLUETOOTH, device.productName?.toString() ?: "Bluetooth", device)
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES ->
                    outputs += AudioOutput(OutputKind.WIRED_HEADSET, context.getString(R.string.output_headphones), device)
                else -> Unit
            }
        }
        return outputs
    }

    // setPreferredAudioDevice is marked unstable in Media3, but it's the only way to route ExoPlayer output
    @OptIn(UnstableApi::class)
    fun selectOutput(output: AudioOutput) {
        PlaybackService.activePlayer?.setPreferredAudioDevice(output.deviceInfo)
    }

    fun release() {
        controller?.release()
        controller = null
    }
}