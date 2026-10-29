package com.duraojnr.auren.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.groupedByAlbum
import com.duraojnr.auren.data.groupedByArtist
import com.duraojnr.auren.data.recentlyAdded
import com.duraojnr.auren.playback.CategoryFilter
import com.duraojnr.auren.playback.PlayerViewModel
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.components.ContentCard
import com.duraojnr.auren.ui.components.EmptyState
import com.duraojnr.auren.ui.components.ListRow
import com.duraojnr.auren.ui.components.ListRowLeadingSize
import com.duraojnr.auren.ui.components.PlayAllButton
import com.duraojnr.auren.ui.components.ScreenTopBar
import com.duraojnr.auren.ui.components.SearchField
import com.duraojnr.auren.ui.components.SectionHeader
import com.duraojnr.auren.ui.components.SelectChip
import com.duraojnr.auren.ui.components.SettingsAction
import com.duraojnr.auren.ui.components.TrackRow
import com.duraojnr.auren.ui.components.floatingListPadding
import com.duraojnr.auren.ui.components.topScrollEdge
import com.duraojnr.auren.ui.theme.AppColors

/** An artist or album the user opened to see its songs before playing. */
private data class OpenCollection(val kind: CategoryFilter, val name: String)

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    var open by remember { mutableStateOf<OpenCollection?>(null) }

    val artists = remember(state.visibleTracks) { state.visibleTracks.groupedByArtist() }
    val albums = remember(state.visibleTracks) { state.visibleTracks.groupedByAlbum() }
    val recent = remember(state.allTracks) { state.allTracks.recentlyAdded() }

    // Detalhe de artista/álbum: derivado da biblioteca completa para não
    // desaparecer se a pesquisa mudar enquanto está aberto
    open?.let { collection ->
        val tracks = remember(state.allTracks, collection) {
            when (collection.kind) {
                CategoryFilter.ARTISTS -> state.allTracks.filter { it.artist == collection.name }
                else -> state.allTracks.filter { it.album == collection.name }
            }
        }
        CollectionDetail(
            title = collection.name,
            subtitle = if (collection.kind == CategoryFilter.ALBUMS) tracks.firstOrNull()?.artist else null,
            tracks = tracks,
            currentTrackId = state.currentTrack?.id,
            onBack = { open = null },
            onPlayAll = { viewModel.playCollection(tracks) },
            onTrackClick = { viewModel.selectTrackInCollection(tracks, it) },
        )
        return
    }

    Column(modifier = modifier.fillMaxSize().background(AppColors.Bg)) {
        ScreenTopBar(
            title = stringResource(R.string.nav_library),
            large = true,
            actions = { SettingsAction(onOpenSettings) },
        )

        SearchField(
            query = state.searchQuery,
            onQueryChange = viewModel::setSearchQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        )
        CategoryChips(selected = state.category, onSelect = viewModel::setCategory)

        when (state.category) {
            CategoryFilter.ALL -> AllTracksContent(
                tracks = state.visibleTracks,
                // Durante uma pesquisa mostramos só resultados
                recent = if (state.searchQuery.isBlank()) recent else emptyList(),
                onPlayRecent = { viewModel.selectTrackInCollection(recent, it) },
                currentTrackId = state.currentTrack?.id,
                onPlayAll = { viewModel.playCollection(state.visibleTracks) },
                onTrackClick = { viewModel.selectTrackInCollection(state.visibleTracks, it) },
            )
            CategoryFilter.ARTISTS -> ArtistList(
                artists = artists.map { it.name to it.tracks },
                onOpen = { open = OpenCollection(CategoryFilter.ARTISTS, it) },
            )
            CategoryFilter.ALBUMS -> AlbumGrid(
                albums = albums.map { Triple(it.name, it.artist, it.tracks) },
                onOpen = { open = OpenCollection(CategoryFilter.ALBUMS, it) },
            )
        }
    }
}

@Composable
private fun CategoryChips(selected: CategoryFilter, onSelect: (CategoryFilter) -> Unit) {
    val labels = listOf(
        CategoryFilter.ALL to stringResource(R.string.category_all),
        CategoryFilter.ARTISTS to stringResource(R.string.category_artists),
        CategoryFilter.ALBUMS to stringResource(R.string.category_albums),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(labels) { (filter, label) ->
            SelectChip(label = label, selected = filter == selected, onClick = { onSelect(filter) })
        }
    }
}

@Composable
private fun AllTracksContent(
    tracks: List<LocalTrack>,
    recent: List<LocalTrack>,
    onPlayRecent: (LocalTrack) -> Unit,
    currentTrackId: Long?,
    onPlayAll: () -> Unit,
    onTrackClick: (LocalTrack) -> Unit,
) {
    if (tracks.isEmpty()) { EmptyState(stringResource(R.string.empty_no_music)); return }

    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.topScrollEdge(listState.canScrollBackward),
        contentPadding = floatingListPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (recent.isNotEmpty()) {
            item { RecentlyAddedRow(recent, onPlay = onPlayRecent) }
        }
        item {
            SectionHeader(
                title = stringResource(R.string.all_songs),
                subtitle = pluralStringResource(R.plurals.track_count, tracks.size, tracks.size),
                action = { PlayAllButton(onPlayAll) },
            )
        }
        items(tracks, key = { it.id }) { track ->
            TrackRow(track, isCurrent = currentTrackId == track.id, onClick = { onTrackClick(track) })
        }
    }
}

/**
 * Grouping by time: what arrived on the device lately. Big artwork makes it
 * the screen's visual anchor; text is kept to title + artist.
 */
@Composable
private fun RecentlyAddedRow(tracks: List<LocalTrack>, onPlay: (LocalTrack) -> Unit) {
    Column(Modifier.padding(bottom = 8.dp)) {
        SectionHeader(title = stringResource(R.string.recently_added))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tracks, key = { it.id }) { track ->
                Column(
                    Modifier
                        .width(136.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onPlay(track) }
                ) {
                    AlbumArt(uri = track.contentUri, sizeDp = 136, shape = MaterialTheme.shapes.medium)
                    Spacer(Modifier.height(6.dp))
                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = AppColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Artists have no images of their own, so a list reads better than a grid of placeholders. */
@Composable
private fun ArtistList(artists: List<Pair<String, List<LocalTrack>>>, onOpen: (String) -> Unit) {
    if (artists.isEmpty()) { EmptyState(stringResource(R.string.empty_no_artists)); return }

    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.topScrollEdge(listState.canScrollBackward),
        contentPadding = floatingListPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(artists, key = { it.first }) { (name, tracks) ->
            ListRow(
                title = name,
                subtitle = pluralStringResource(R.plurals.track_count, tracks.size, tracks.size),
                onClick = { onOpen(name) },
                leading = { AlbumArt(uri = tracks.first().contentUri, sizeDp = ListRowLeadingSize, shape = CircleShape) },
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = AppColors.Muted,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                },
            )
        }
    }
}

@Composable
private fun AlbumGrid(albums: List<Triple<String, String, List<LocalTrack>>>, onOpen: (String) -> Unit) {
    if (albums.isEmpty()) { EmptyState(stringResource(R.string.empty_no_albums)); return }

    val gridState = rememberLazyGridState()
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.topScrollEdge(gridState.canScrollBackward),
        contentPadding = floatingListPadding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(albums, key = { it.first }) { (name, artist, tracks) ->
            ContentCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(name) }
            ) {
                // Capa concêntrica com o cartão: 16 (forma grande) − 8 de margem = 8 (forma pequena)
                Column(modifier = Modifier.padding(8.dp)) {
                    AlbumArt(
                        uri = tracks.first().contentUri,
                        sizeDp = 160,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        shape = MaterialTheme.shapes.small,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(name, style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "$artist · ${pluralStringResource(R.plurals.track_count, tracks.size, tracks.size)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Songs of one artist/album, shown before anything plays. */
@Composable
private fun CollectionDetail(
    title: String,
    subtitle: String?,
    tracks: List<LocalTrack>,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (LocalTrack) -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(AppColors.Bg)) {
        ScreenTopBar(title = title, onBack = onBack)
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.topScrollEdge(listState.canScrollBackward),
            contentPadding = floatingListPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                val count = pluralStringResource(R.plurals.track_count, tracks.size, tracks.size)
                SectionHeader(
                    title = subtitle ?: count,
                    subtitle = if (subtitle != null) count else null,
                    action = { if (tracks.isNotEmpty()) PlayAllButton(onPlayAll) },
                )
            }
            items(tracks, key = { it.id }) { track ->
                TrackRow(track, isCurrent = currentTrackId == track.id, onClick = { onTrackClick(track) })
            }
        }
    }
}
