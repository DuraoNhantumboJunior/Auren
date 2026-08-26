package com.duraojnr.auren.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.AlbumGroup
import com.duraojnr.auren.data.ArtistGroup
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.PlaylistEntity
import com.duraojnr.auren.data.toMinutesSeconds
import com.duraojnr.auren.playback.AudioOutput
import com.duraojnr.auren.playback.CategoryFilter
import com.duraojnr.auren.playback.PlayerViewModel
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.components.SplitWaveform
import com.duraojnr.auren.ui.theme.AppColors

/** NOTE: loadLibrary() is triggered once from MainScaffold (which owns this same
 *  ViewModel instance), so the mini-player/Now Playing overlay work even when
 *  the user hasn't opened this tab yet. */
@Composable
fun PlayerScreen(modifier: Modifier = Modifier, viewModel: PlayerViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize().background(AppColors.Bg)) {
        TopBarWithTimer(
            sleepMinutes = state.sleepTimerMinutesRemaining,
            onSetTimer = viewModel::setSleepTimer,
            onCancelTimer = viewModel::cancelSleepTimer,
        )

        Box(Modifier.padding(horizontal = 20.dp)) { SplitWaveform(compact = true) }

        SearchBar(query = state.searchQuery, onQueryChange = viewModel::setSearchQuery)
        CategoryChips(selected = state.category, onSelect = viewModel::setCategory)

        if (state.availableOutputs.isNotEmpty()) {
            OutputPicker(state.availableOutputs, state.selectedOutput, viewModel::selectOutput)
        }

        Spacer(Modifier.height(4.dp))

        when (state.category) {
            CategoryFilter.ALL -> AllTracksContent(
                tracks = state.visibleTracks,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onPlayAll = { viewModel.playCollection(state.visibleTracks) },
                onTrackClick = { viewModel.selectTrackInCollection(state.visibleTracks, it) },
            )
            CategoryFilter.ARTISTS -> GroupedContent(
                sections = viewModel.groupedByArtist().map { it.name to it.tracks },
                currentTrackId = state.currentTrack?.id,
                onPlayAllInGroup = { tracks -> viewModel.playCollection(tracks) },
                onTrackClick = { tracks, track -> viewModel.selectTrackInCollection(tracks, track) },
                emptyMessage = stringResource(R.string.empty_no_artists),
            )
            CategoryFilter.ALBUMS -> {
                val groups = viewModel.groupedByAlbum()
                GroupedContent(
                    sections = groups.map { "${it.name} · ${it.artist}" to it.tracks },
                    currentTrackId = state.currentTrack?.id,
                    onPlayAllInGroup = { tracks -> viewModel.playCollection(tracks) },
                    onTrackClick = { tracks, track -> viewModel.selectTrackInCollection(tracks, track) },
                    emptyMessage = stringResource(R.string.empty_no_albums),
                )
            }
            CategoryFilter.PLAYLISTS -> PlaylistsSection(
                state = state,
                onCreatePlaylist = viewModel::createPlaylist,
                onOpenPlaylist = viewModel::openPlaylist,
                onClosePlaylist = viewModel::closePlaylist,
                onDeletePlaylist = viewModel::deletePlaylist,
                onAddTracks = viewModel::addTracksToPlaylist,
                onRemoveTrack = viewModel::removeFromPlaylist,
                onPlayAll = { tracks -> viewModel.playCollection(tracks) },
                onTrackClick = { tracks, track -> viewModel.selectTrackInCollection(tracks, track) },
            )
        }
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
            .background(AppColors.Surface, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⌕", color = AppColors.MutedDim, fontSize = 14.sp)
        Spacer(Modifier.width(8.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.TextPrimary, fontSize = 13.sp),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) Text(stringResource(R.string.search_placeholder), color = AppColors.MutedDim, fontSize = 13.sp)
                inner()
            },
        )
    }
}

@Composable
private fun CategoryChips(selected: CategoryFilter, onSelect: (CategoryFilter) -> Unit) {
    val labels = listOf(
        CategoryFilter.ALL to stringResource(R.string.category_all),
        CategoryFilter.ARTISTS to stringResource(R.string.category_artists),
        CategoryFilter.ALBUMS to stringResource(R.string.category_albums),
        CategoryFilter.PLAYLISTS to stringResource(R.string.category_playlists),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 6.dp),
    ) {
        items(labels) { (filter, label) ->
            val active = filter == selected
            Box(
                modifier = Modifier.background(if (active) AppColors.Signal else AppColors.Surface, RoundedCornerShape(10.dp))
                    .clickable { onSelect(filter) }.padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(label, color = if (active) Color(0xFF161206) else AppColors.Muted, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun OutputPicker(outputs: List<AudioOutput>, selected: AudioOutput?, onSelect: (AudioOutput) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        outputs.forEach { output ->
            val active = output == selected
            Box(
                modifier = Modifier.background(if (active) AppColors.ChannelB else AppColors.Surface, RoundedCornerShape(10.dp))
                    .clickable { onSelect(output) }.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(output.label, color = if (active) Color(0xFF06211D) else AppColors.Muted, fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun PlayAllButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.background(AppColors.Signal, RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(stringResource(R.string.play_all), color = Color(0xFF161206), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AllTracksContent(
    tracks: List<LocalTrack>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onPlayAll: () -> Unit,
    onTrackClick: (LocalTrack) -> Unit,
) {
    if (tracks.isEmpty()) { EmptyState(stringResource(R.string.empty_no_music)); return }
    LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { PlayAllButton(onPlayAll); Spacer(Modifier.height(2.dp)) }
        items(tracks, key = { it.id }) { track ->
            TrackRow(track, currentTrackId == track.id && isPlaying, onClick = { onTrackClick(track) })
        }
    }
}

@Composable
private fun GroupedContent(
    sections: List<Pair<String, List<LocalTrack>>>,
    currentTrackId: Long?,
    onPlayAllInGroup: (List<LocalTrack>) -> Unit,
    onTrackClick: (List<LocalTrack>, LocalTrack) -> Unit,
    emptyMessage: String,
) {
    if (sections.isEmpty()) { EmptyState(emptyMessage); return }
    LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
        sections.forEach { (name, tracks) ->
            item {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, color = AppColors.MutedDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("▶", color = AppColors.Signal, fontSize = 13.sp, modifier = Modifier.clickable { onPlayAllInGroup(tracks) }.padding(4.dp))
                }
            }
            items(tracks, key = { it.id }) { track ->
                TrackRow(track, currentTrackId == track.id, onClick = { onTrackClick(tracks, track) })
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PlaylistsSection(
    state: com.duraojnr.auren.playback.PlayerUiState,
    onCreatePlaylist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onClosePlaylist: () -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTracks: (Long, List<LocalTrack>) -> Unit,
    onRemoveTrack: (Long, LocalTrack) -> Unit,
    onPlayAll: (List<LocalTrack>) -> Unit,
    onTrackClick: (List<LocalTrack>, LocalTrack) -> Unit,
) {
    val openId = state.selectedPlaylistId
    if (openId != null) {
        val playlistName = state.playlists.firstOrNull { it.id == openId }?.name ?: ""
        PlaylistDetail(
            playlistId = openId,
            playlistName = playlistName,
            tracks = state.playlistTracks,
            allTracks = state.allTracks,
            onBack = onClosePlaylist,
            onPlayAll = { onPlayAll(state.playlistTracks) },
            onTrackClick = { onTrackClick(state.playlistTracks, it) },
            onRemove = { onRemoveTrack(openId, it) },
            onAddTracks = { onAddTracks(openId, it) },
        )
        return
    }

    var newName by remember { mutableStateOf("") }
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.text.BasicTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.TextPrimary, fontSize = 13.sp),
                modifier = Modifier.weight(1f).background(AppColors.Surface, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                decorationBox = { inner ->
                    if (newName.isEmpty()) Text(stringResource(R.string.new_playlist_placeholder), color = AppColors.MutedDim, fontSize = 13.sp)
                    inner()
                },
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.background(AppColors.Signal, RoundedCornerShape(10.dp))
                    .clickable { if (newName.isNotBlank()) { onCreatePlaylist(newName.trim()); newName = "" } }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(stringResource(R.string.create), color = Color(0xFF161206), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (state.playlists.isEmpty()) {
        EmptyState(stringResource(R.string.empty_no_playlists))
    } else {
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.playlists, key = { it.id }) { playlist ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(AppColors.Surface, RoundedCornerShape(12.dp))
                        .clickable { onOpenPlaylist(playlist.id) }.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(playlist.name, color = AppColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text("✕", color = AppColors.MutedDim, fontSize = 13.sp, modifier = Modifier.clickable { onDeletePlaylist(playlist.id) }.padding(6.dp))
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetail(
    playlistId: Long,
    playlistName: String,
    tracks: List<LocalTrack>,
    allTracks: List<LocalTrack>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (LocalTrack) -> Unit,
    onRemove: (LocalTrack) -> Unit,
    onAddTracks: (List<LocalTrack>) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("←", color = AppColors.TextPrimary, fontSize = 18.sp, modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
            Text(playlistName, color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                text = if (picking) stringResource(R.string.done) else stringResource(R.string.add_tracks),
                color = AppColors.Signal,
                fontSize = 12.sp,
                modifier = Modifier.clickable {
                    if (picking && selectedIds.isNotEmpty()) {
                        onAddTracks(allTracks.filter { it.id in selectedIds })
                        selectedIds = emptySet()
                    }
                    picking = !picking
                },
            )
        }

        if (picking) {
            val pickable = allTracks.filter { candidate -> tracks.none { it.id == candidate.id } }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(pickable, key = { it.id }) { track ->
                    val checked = track.id in selectedIds
                    Row(
                        Modifier.fillMaxWidth().background(AppColors.Surface, RoundedCornerShape(10.dp))
                            .clickable { selectedIds = if (checked) selectedIds - track.id else selectedIds + track.id }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (checked) "☑" else "☐", color = if (checked) AppColors.Signal else AppColors.MutedDim, modifier = Modifier.padding(end = 10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = AppColors.TextPrimary, fontSize = 13.sp)
                            Text(track.artist, color = AppColors.MutedDim, fontSize = 11.sp)
                        }
                    }
                }
            }
            return
        }

        if (tracks.isEmpty()) {
            EmptyState(stringResource(R.string.empty_playlist_tracks))
        } else {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) { PlayAllButton(onPlayAll) }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks, key = { it.id }) { track ->
                    Row(
                        Modifier.fillMaxWidth().background(AppColors.Surface, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).clickable { onTrackClick(track) }) {
                            Text(track.title, color = AppColors.TextPrimary, fontSize = 13.sp)
                            Text(track.artist, color = AppColors.MutedDim, fontSize = 11.sp)
                        }
                        Text("✕", color = AppColors.MutedDim, fontSize = 14.sp, modifier = Modifier.clickable { onRemove(track) }.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(text, color = AppColors.MutedDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = AppColors.MutedDim, fontSize = 13.sp)
    }
}

@Composable
private fun TrackRow(track: LocalTrack, isPlaying: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(AppColors.Surface, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(uri = track.contentUri, sizeDp = 40)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = AppColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(track.artist, color = AppColors.MutedDim, fontSize = 11.5.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(track.durationMs.toMinutesSeconds(), color = AppColors.Muted, fontSize = 11.sp)
            if (isPlaying) Text(stringResource(R.string.now_playing_track_label), color = AppColors.Signal, fontSize = 10.sp)
        }
    }
}

@Composable
private fun TopBarWithTimer(sleepMinutes: Int?, onSetTimer: (Int) -> Unit, onCancelTimer: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 44.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(stringResource(R.string.channel_label), color = AppColors.MutedDim, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(stringResource(R.string.nav_player), color = AppColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Box {
            Box(
                modifier = Modifier.background(AppColors.Surface, RoundedCornerShape(10.dp)).clickable { menuOpen = true }.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = sleepMinutes?.let { "⏱ ${it}min" } ?: "⏱ ${stringResource(R.string.sleep_timer_button)}",
                    color = if (sleepMinutes != null) AppColors.Signal else AppColors.Muted,
                    fontSize = 11.sp,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                listOf(15, 30, 45, 60).forEach { minutes ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sleep_timer_minutes_option, minutes)) },
                        onClick = { onSetTimer(minutes); menuOpen = false },
                    )
                }
                if (sleepMinutes != null) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.sleep_timer_cancel)) }, onClick = { onCancelTimer(); menuOpen = false })
                }
            }
        }
    }
}