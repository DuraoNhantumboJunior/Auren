package com.duraojnr.auren.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.feature.common.rememberTrackActions
import com.duraojnr.auren.feature.discover.DiscoverViewModel
import com.duraojnr.auren.feature.discover.VideoCard
import com.duraojnr.auren.feature.library.LibraryViewModel
import com.duraojnr.auren.playback.PlaybackViewModel
import com.duraojnr.auren.ui.designsystem.AlbumArt
import com.duraojnr.auren.ui.designsystem.ListRow
import com.duraojnr.auren.ui.designsystem.ListRowLeadingShape
import com.duraojnr.auren.ui.designsystem.ListRowLeadingSize
import com.duraojnr.auren.ui.designsystem.ScreenScaffold
import com.duraojnr.auren.ui.designsystem.SearchField
import com.duraojnr.auren.ui.designsystem.SectionHeader
import com.duraojnr.auren.ui.designsystem.SegmentedControl
import com.duraojnr.auren.ui.designsystem.TrackRow
import com.duraojnr.auren.ui.designsystem.floatingListPadding
import com.duraojnr.auren.ui.designsystem.largeTitle
import com.duraojnr.auren.ui.designsystem.rememberCollapsed
import com.duraojnr.auren.ui.navigation.AppTab
import com.duraojnr.auren.ui.navigation.LocalNavigator
import com.duraojnr.auren.ui.navigation.Route
import com.duraojnr.auren.ui.theme.AppColors

private const val SCOPE_LIBRARY = 0
private const val SCOPE_YOUTUBE = 1

/**
 * Search gets its own tab (iOS pattern): one field, scoped with a segmented
 * control to your library (live, as you type) or YouTube (on submit, since
 * each YouTube search costs API quota).
 */
@Composable
fun SearchScreen() {
    val library: LibraryViewModel = viewModel()
    val discover: DiscoverViewModel = viewModel()
    val playback: PlaybackViewModel = viewModel()
    val navigator = LocalNavigator.current
    val tracks by library.tracks.collectAsState()
    val youtube by discover.search.collectAsState()
    val playbackState by playback.uiState.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableIntStateOf(SCOPE_LIBRARY) }
    val results = remember(query, tracks) { library.search(query) }
    val listState = rememberLazyListState()
    val title = stringResource(R.string.nav_search)

    ScreenScaffold(title = title, collapsed = rememberCollapsed(listState)) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            largeTitle(title)
            item(key = "field") {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = { if (scope == SCOPE_YOUTUBE) discover.searchYouTube(query) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "scope") {
                SegmentedControl(
                    options = listOf(stringResource(R.string.search_scope_library), stringResource(R.string.search_scope_youtube)),
                    selectedIndex = scope,
                    onSelect = { selected ->
                        scope = selected
                        if (selected == SCOPE_YOUTUBE && query.isNotBlank()) discover.searchYouTube(query)
                    },
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }

            when {
                query.isBlank() -> item(key = "prompt") { Hint(stringResource(R.string.search_prompt)) }

                scope == SCOPE_LIBRARY -> {
                    if (results.isEmpty) item(key = "none") { Hint(stringResource(R.string.discover_no_results, query)) }
                    if (results.songs.isNotEmpty()) {
                        item(key = "songs-h") { SectionHeader(stringResource(R.string.library_songs)) }
                        items(results.songs.take(20), key = { "song-${it.id}" }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = track.id == playbackState.currentTrack?.id,
                                onClick = { playback.play(results.songs, track) },
                                actions = rememberTrackActions(track),
                            )
                        }
                    }
                    if (results.artists.isNotEmpty()) {
                        item(key = "artists-h") { SectionHeader(stringResource(R.string.category_artists)) }
                        items(results.artists, key = { "artist-${it.name}" }) { artist ->
                            ListRow(
                                title = artist.name,
                                subtitle = pluralStringResource(R.plurals.track_count, artist.tracks.size, artist.tracks.size),
                                onClick = { navigator.push(Route.Artist(artist.name)) },
                                leading = { AlbumArt(artist.tracks.first().contentUri, ListRowLeadingSize, shape = CircleShape) },
                                trailing = { Chevron() },
                            )
                        }
                    }
                    if (results.albums.isNotEmpty()) {
                        item(key = "albums-h") { SectionHeader(stringResource(R.string.category_albums)) }
                        items(results.albums, key = { "album-${it.name}" }) { album ->
                            ListRow(
                                title = album.name,
                                subtitle = album.artist,
                                onClick = { navigator.push(Route.Album(album.name)) },
                                leading = { AlbumArt(album.tracks.first().contentUri, ListRowLeadingSize, shape = ListRowLeadingShape) },
                                trailing = { Chevron() },
                            )
                        }
                    }
                }

                youtube.query != query.trim() && !youtube.isLoading ->
                    item(key = "submit") { Hint(stringResource(R.string.search_youtube_submit)) }
                youtube.isLoading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.Signal, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    }
                }
                youtube.error -> item(key = "error") { Hint(stringResource(R.string.discover_load_error)) }
                youtube.results.isEmpty() -> item(key = "none") { Hint(stringResource(R.string.discover_no_results, query)) }
                else -> items(youtube.results.size, key = { "yt-${youtube.results[it].videoId}" }) { index ->
                    Box(Modifier.clip(MaterialTheme.shapes.large)) {
                        VideoCard(video = youtube.results[index], onClick = {
                            // O vídeo abre no Descobrir, onde está o player
                            discover.playCollection(youtube.results, index)
                            navigator.selectTab(AppTab.DISCOVER)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted, modifier = Modifier.padding(vertical = 16.dp))
}

@Composable
private fun Chevron() {
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = AppColors.Muted, modifier = Modifier.padding(end = 8.dp))
}
