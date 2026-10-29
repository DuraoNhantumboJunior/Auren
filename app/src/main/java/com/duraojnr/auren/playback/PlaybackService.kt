package com.duraojnr.auren.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.duraojnr.auren.MainActivity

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

        // Tapping the notification opens MainActivity with an action flag,
        // which MainActivity reads to jump straight to the Now Playing screen.
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_NOW_PLAYING
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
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
        const val ACTION_OPEN_NOW_PLAYING = "com.duraojnr.auren.OPEN_NOW_PLAYING"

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