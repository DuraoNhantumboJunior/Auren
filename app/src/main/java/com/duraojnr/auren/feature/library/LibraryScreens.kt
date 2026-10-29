package com.duraojnr.auren.feature.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.feature.common.LocalAddToPlaylist
import com.duraojnr.auren.feature.common.rememberTrackActions
import com.duraojnr.auren.playback.PlaybackViewModel
import com.duraojnr.auren.ui.designsystem.AlbumArt
import com.duraojnr.auren.ui.designsystem.ContextMenuArea
import com.duraojnr.auren.ui.designsystem.EmptyState
import com.duraojnr.auren.ui.designsystem.GroupedRow
import com.duraojnr.auren.ui.designsystem.InsetGroupedSection
import com.duraojnr.auren.ui.designsystem.LargeTitle
import com.duraojnr.auren.ui.designsystem.ListRow
import com.duraojnr.auren.ui.designsystem.ListRowLeadingSize
import com.duraojnr.auren.ui.designsystem.PlayShuffleButtons
import com.duraojnr.auren.ui.designsystem.RowAction
import com.duraojnr.auren.ui.designsystem.ScreenScaffold
import com.duraojnr.auren.ui.designsystem.SectionHeader
import com.duraojnr.auren.ui.designsystem.SettingsAction
import com.duraojnr.auren.ui.designsystem.TrackRow
import com.duraojnr.auren.ui.designsystem.floatingListPadding
import com.duraojnr.auren.ui.designsystem.largeTitle
import com.duraojnr.auren.ui.designsystem.rememberCollapsed
import com.duraojnr.auren.ui.navigation.LocalNavigator
import com.duraojnr.auren.ui.navigation.Route
import com.duraojnr.auren.ui.theme.AppColors

// ---------------------------------------------------------------------------
// Library — organised like Apple Music: a short list of sections to drill
// into, then what's new. Each section is its own screen on the tab's stack.
// ---------------------------------------------------------------------------

@Composable
fun LibraryHomeScreen(onOpenSettings: () -> Unit) {
    val library: LibraryViewModel = viewModel()
    val playback: PlaybackViewModel = viewModel()
    val navigator = LocalNavigator.current
    val recent by library.recentlyAdded.collectAsState()
    val tracks by library.tracks.collectAsState()
    val loaded by library.loaded.collectAsState()
    val listState = rememberLazyListState()
    val title = stringResource(R.string.nav_library)

    ScreenScaffold(
        title = title,
        collapsed = rememberCollapsed(listState),
        actions = { SettingsAction(onOpenSettings) },
    ) { padding ->
        LazyColumn(state = listState, contentPadding = floatingListPadding(top = padding.calculateTopPadding())) {
            largeTitle(title)
            item(key = "sections") {
                InsetGroupedSection {
                    GroupedRow(stringResource(R.string.category_playlists), { navigator.push(Route.Playlists) }, icon = Icons.AutoMirrored.Rounded.PlaylistPlay, showDivider = true)
                    GroupedRow(stringResource(R.string.category_artists), { navigator.push(Route.Artists) }, icon = Icons.Rounded.Person, showDivider = true)
                    GroupedRow(stringResource(R.string.category_albums), { navigator.push(Route.Albums) }, icon = Icons.Rounded.Album, showDivider = true)
                    GroupedRow(stringResource(R.string.library_songs), { navigator.push(Route.Songs) }, icon = Icons.Rounded.MusicNote)
                }
            }
            if (recent.isNotEmpty()) {
                item(key = "recent-header") { SectionHeader(stringResource(R.string.recently_added)) }
                // Coleção em grelha: imagens grandes, pouco texto, espaçamento constante
                recent.chunked(2).forEach { pair ->
                    item(key = "recent-${pair.first().id}") {
                        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { track ->
                                TrackTile(
                                    track = track,
                                    onClick = { playback.play(recent, track) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            if (loaded && tracks.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.empty_no_music),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )
                }
            }
        }
    }
}

/** A song as a square artwork tile with title and artist (collections/grids). */
@Composable
private fun TrackTile(track: LocalTrack, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ContextMenuArea(actions = rememberTrackActions(track), onClick = onClick, modifier = modifier) {
        Column {
            AlbumArt(
                uri = track.contentUri,
                sizeDp = 180,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                shape = MaterialTheme.shapes.medium,
            )
            Spacer(Modifier.height(6.dp))
            Text(track.title, style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = AppColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// --- Músicas ---

@Composable
fun SongsScreen() {
    val library: LibraryViewModel = viewModel()
    val tracks by library.tracks.collectAsState()
    TrackCollectionScreen(title = stringResource(R.string.library_songs), subtitle = null, tracks = tracks)
}

// --- Artistas ---

@Composable
fun ArtistsScreen() {
    val library: LibraryViewModel = viewModel()
    val navigator = LocalNavigator.current
    val artists by library.artists.collectAsState()
    val listState = rememberLazyListState()
    val title = stringResource(R.string.category_artists)

    ScreenScaffold(title = title, collapsed = rememberCollapsed(listState), onBack = { navigator.pop() }) { padding ->
        if (artists.isEmpty()) { EmptyState(stringResource(R.string.empty_no_artists)); return@ScreenScaffold }
        LazyColumn(
            state = listState,
            contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            largeTitle(title)
            items(artists, key = { it.name }) { artist ->
                ListRow(
                    title = artist.name,
                    subtitle = pluralStringResource(R.plurals.track_count, artist.tracks.size, artist.tracks.size),
                    onClick = { navigator.push(Route.Artist(artist.name)) },
                    leading = { AlbumArt(uri = artist.tracks.first().contentUri, sizeDp = ListRowLeadingSize, shape = CircleShape) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = AppColors.Muted, modifier = Modifier.padding(end = 8.dp)) },
                )
            }
        }
    }
}

@Composable
fun ArtistScreen(name: String) {
    val library: LibraryViewModel = viewModel()
    val all by library.tracks.collectAsState()
    val tracks = remember(all, name) { all.filter { it.artist == name } }
    TrackCollectionScreen(
        title = name,
        subtitle = pluralStringResource(R.plurals.track_count, tracks.size, tracks.size),
        tracks = tracks,
    )
}

// --- Álbuns ---

@Composable
fun AlbumsScreen() {
    val library: LibraryViewModel = viewModel()
    val playback: PlaybackViewModel = viewModel()
    val navigator = LocalNavigator.current
    val addToPlaylist = LocalAddToPlaylist.current
    val albums by library.albums.collectAsState()
    val gridState = rememberLazyGridState()
    val title = stringResource(R.string.category_albums)
    val playLabel = stringResource(R.string.play)
    val shuffleLabel = stringResource(R.string.shuffle)
    val addLabel = stringResource(R.string.add_to_playlist)

    ScreenScaffold(title = title, collapsed = rememberCollapsed(gridState), onBack = { navigator.pop() }) { padding ->
        if (albums.isEmpty()) { EmptyState(stringResource(R.string.empty_no_albums)); return@ScreenScaffold }
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "large-title", span = { GridItemSpan(maxLineSpan) }) { LargeTitle(title) }
            items(albums, key = { it.name }) { album ->
                val actions = remember(album) {
                    listOf(
                        RowAction(playLabel, Icons.Rounded.PlayArrow) { playback.play(album.tracks) },
                        RowAction(shuffleLabel, Icons.Rounded.Shuffle) { playback.shuffle(album.tracks) },
                        RowAction(addLabel, Icons.Rounded.Add) { addToPlaylist(album.tracks) },
                    )
                }
                ContextMenuArea(actions = actions, onClick = { navigator.push(Route.Album(album.name)) }) {
                    Column {
                        AlbumArt(
                            uri = album.tracks.first().contentUri,
                            sizeDp = 180,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            shape = MaterialTheme.shapes.medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(album.name, style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(album.artist, style = MaterialTheme.typography.bodySmall, color = AppColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Album page: big artwork header, title, artist (tappable), Play/Shuffle, then the songs. */
@Composable
fun AlbumScreen(name: String) {
    val library: LibraryViewModel = viewModel()
    val playback: PlaybackViewModel = viewModel()
    val playbackState by playback.uiState.collectAsState()
    val navigator = LocalNavigator.current
    val all by library.tracks.collectAsState()
    val tracks = remember(all, name) { all.filter { it.album == name } }
    val listState = rememberLazyListState()

    ScreenScaffold(title = name, collapsed = rememberCollapsed(listState, threshold = 320), onBack = { navigator.pop() }) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    tracks.firstOrNull()?.let { first ->
                        AlbumArt(
                            uri = first.contentUri,
                            sizeDp = 240,
                            modifier = Modifier.fillMaxWidth(0.7f).aspectRatio(1f),
                            shape = MaterialTheme.shapes.large,
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(name, style = MaterialTheme.typography.headlineSmall, color = AppColors.TextPrimary, textAlign = TextAlign.Center)
                        Text(
                            first.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.Signal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .then(Modifier.clickableWithRole { navigator.push(Route.Artist(first.artist)) }),
                        )
                    }
                    PlayShuffleButtons(onPlay = { playback.play(tracks) }, onShuffle = { playback.shuffle(tracks) })
                }
            }
            trackItems(tracks, playbackState.currentTrack?.id, onPlay = { playback.play(tracks, it) })
        }
    }
}

// --- Partilhado ---

/** A titled list of songs with Play/Shuffle on top — Songs, an artist's songs. */
@Composable
private fun TrackCollectionScreen(title: String, subtitle: String?, tracks: List<LocalTrack>) {
    val playback: PlaybackViewModel = viewModel()
    val playbackState by playback.uiState.collectAsState()
    val navigator = LocalNavigator.current
    val listState = rememberLazyListState()

    ScreenScaffold(title = title, collapsed = rememberCollapsed(listState), onBack = { navigator.pop() }) { padding ->
        if (tracks.isEmpty()) { EmptyState(stringResource(R.string.empty_no_music)); return@ScreenScaffold }
        LazyColumn(
            state = listState,
            contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            largeTitle(title, subtitle)
            item(key = "play-shuffle") { PlayShuffleButtons(onPlay = { playback.play(tracks) }, onShuffle = { playback.shuffle(tracks) }) }
            trackItems(tracks, playbackState.currentTrack?.id, onPlay = { playback.play(tracks, it) })
        }
    }
}

private fun LazyListScope.trackItems(tracks: List<LocalTrack>, currentTrackId: Long?, onPlay: (LocalTrack) -> Unit) {
    items(tracks, key = { it.id }) { track ->
        TrackRow(
            track = track,
            isCurrent = track.id == currentTrackId,
            onClick = { onPlay(track) },
            actions = rememberTrackActions(track),
        )
    }
}

@Composable
private fun Modifier.clickableWithRole(onClick: () -> Unit): Modifier =
    this.then(Modifier.clip(MaterialTheme.shapes.small).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick))
