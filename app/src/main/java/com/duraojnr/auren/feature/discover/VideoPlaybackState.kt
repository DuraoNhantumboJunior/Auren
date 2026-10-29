package com.duraojnr.auren.feature.discover

import androidx.compose.runtime.mutableStateOf

/**
 * Whether a YouTube video is currently loaded/playing. MainActivity reads
 * this to decide whether to enter Picture-in-Picture when the user leaves
 * the app — this is what lets the video keep playing (visibly, in a small
 * window, as YouTube's terms require) without pinning the user to this screen.
 */
object VideoPlaybackState {
    val isActive = mutableStateOf(false)

    /** True while the activity is shown as a PiP window — the UI then shows only the video. */
    val isInPip = mutableStateOf(false)
}
