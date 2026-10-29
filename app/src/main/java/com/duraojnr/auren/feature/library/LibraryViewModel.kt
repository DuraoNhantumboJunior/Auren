package com.duraojnr.auren.feature.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duraojnr.auren.data.AlbumGroup
import com.duraojnr.auren.data.ArtistGroup
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.TrackLibrary
import com.duraojnr.auren.data.groupedByAlbum
import com.duraojnr.auren.data.groupedByArtist
import com.duraojnr.auren.data.matchingSearch
import com.duraojnr.auren.data.recentlyAdded
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Results of searching the local library, grouped by kind. */
data class LibrarySearchResults(
    val songs: List<LocalTrack> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
) {
    val isEmpty: Boolean get() = songs.isEmpty() && artists.isEmpty() && albums.isEmpty()
}

/** The device's music, organised the way the Library screens show it. */
class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    val tracks: StateFlow<List<LocalTrack>> = TrackLibrary.tracks
    val loaded: StateFlow<Boolean> = TrackLibrary.loaded

    val artists: StateFlow<List<ArtistGroup>> =
        tracks.map { it.groupedByArtist() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<AlbumGroup>> =
        tracks.map { it.groupedByAlbum() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Grouping by time: what arrived on the device in the last 30 days. */
    val recentlyAdded: StateFlow<List<LocalTrack>> =
        tracks.map { it.recentlyAdded() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { TrackLibrary.load(getApplication()) }
    }

    fun search(query: String): LibrarySearchResults {
        if (query.isBlank()) return LibrarySearchResults()
        val q = query.trim().lowercase()
        // Derivado diretamente das faixas: artists/albums só se atualizam enquanto alguém os observa
        val all = tracks.value
        return LibrarySearchResults(
            songs = all.matchingSearch(query),
            artists = all.groupedByArtist().filter { it.name.lowercase().contains(q) },
            albums = all.groupedByAlbum().filter { it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) },
        )
    }
}
