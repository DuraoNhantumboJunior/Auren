package com.duraojnr.auren.playback

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * Keeps playback (and its notification/lock-screen controls) alive even
 * when the app is backgrounded or the screen is off. The system talks to
 * this service through the MediaSession; the app's own UI talks to it
 * through a MediaController (see PlayerConnection.kt).
 */
class PlaybackService : MediaSessionService() {

    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build()
        mediaSession = MediaSession.Builder(this, player).build()
        activePlayer = player
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = mediaSession

    override fun onDestroy() {
        mediaSession.run {
            player.release()
            release()
        }
        activePlayer = null
        super.onDestroy()
    }

    companion object {
        /**
         * Direct reference to the running ExoPlayer, used ONLY for
         * ExoPlayer-specific calls (like setPreferredAudioDevice) that
         * aren't part of the common Player interface MediaController
         * exposes. Everyday controls (play/pause/seek) should go through
         * PlayerConnection's MediaController instead.
         */
        var activePlayer: ExoPlayer? = null
            private set
    }
}