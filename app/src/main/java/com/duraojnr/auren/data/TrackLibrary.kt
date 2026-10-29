package com.duraojnr.auren.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The device's music, loaded once and shared by every screen (library,
 * playlists, search). Reading MediaStore happens off the main thread.
 */
object TrackLibrary {
    private val _tracks = MutableStateFlow<List<LocalTrack>>(emptyList())
    val tracks: StateFlow<List<LocalTrack>> = _tracks.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val mutex = Mutex()

    suspend fun load(context: Context, force: Boolean = false) = mutex.withLock {
        if (_loaded.value && !force) return@withLock
        _tracks.value = withContext(Dispatchers.IO) { LocalTrackRepository.loadTracks(context.applicationContext) }
        _loaded.value = true
    }
}
