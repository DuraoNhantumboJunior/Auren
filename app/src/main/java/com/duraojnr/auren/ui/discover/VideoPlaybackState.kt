package com.duraojnr.auren.ui.discover

import androidx.compose.runtime.mutableStateOf

/**
 * Whether a YouTube video is currently loaded/playing. MainActivity reads
 * this in onUserLeaveHint() to decide whether to enter Picture-in-Picture
 * when the user navigates away — this is what lets the video keep playing
 * (visibly, in a small window) without pinning the user to this screen.
 */
object VideoPlaybackState {
    val isActive = mutableStateOf(false)
}