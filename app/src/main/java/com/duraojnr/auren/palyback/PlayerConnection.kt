package com.duraojnr.auren.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.google.common.util.concurrent.MoreExecutors

enum class OutputKind { SPEAKER, BLUETOOTH, WIRED_HEADSET }

data class AudioOutput(val kind: OutputKind, val label: String, val deviceInfo: AudioDeviceInfo?)

private fun LocalTrack.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setUri(contentUri)
        .setMediaId(id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build(),
        )
        .build()

/**
 * The app's connection to PlaybackService. Everyday controls (play,
 * pause, load a queue) go through a MediaController, which keeps the
 * UI in sync with whatever is happening in the notification/lock screen
 * too. Output-device selection is the one exception — see selectOutput().
 */
class PlayerConnection(private val context: Context) {

    private var controller: MediaController? = null

    fun connect(
        onReady: () -> Unit,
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
            onReady()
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

    fun selectOutput(output: AudioOutput) {
        // ExoPlayer-specific API — not on the common Player interface, so
        // this talks directly to the player instance inside PlaybackService.
        PlaybackService.activePlayer?.setPreferredAudioDevice(output.deviceInfo)
    }

    fun release() {
        controller?.release()
        controller = null
    }
}