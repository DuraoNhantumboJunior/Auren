package com.duraojnr.auren.data

/** Simple in-memory groupings over the flat track list — no extra queries needed. */

data class ArtistGroup(val name: String, val tracks: List<LocalTrack>)
data class AlbumGroup(val name: String, val artist: String, val tracks: List<LocalTrack>)

fun List<LocalTrack>.groupedByArtist(): List<ArtistGroup> =
    groupBy { it.artist }
        .toSortedMap()
        .map { (artist, tracks) -> ArtistGroup(artist, tracks) }

fun List<LocalTrack>.groupedByAlbum(): List<AlbumGroup> =
    groupBy { it.album }
        .toSortedMap()
        .map { (album, tracks) -> AlbumGroup(album, tracks.first().artist, tracks) }

fun List<LocalTrack>.matchingSearch(query: String): List<LocalTrack> {
    if (query.isBlank()) return this
    val q = query.trim().lowercase()
    return filter {
        it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
    }
}