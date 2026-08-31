package com.duraojnr.auren.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.toMinutesSeconds
import com.duraojnr.auren.playback.CategoryFilter
import com.duraojnr.auren.playback.PlayerViewModel
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.components.GlassCard
import com.duraojnr.auren.ui.components.SplitWaveform
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun PlayerScreen(modifier: Modifier = Modifier, viewModel: PlayerViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize().background(AppColors.Bg)) {
        TopBarWithTimer(
            sleepMinutes = state.sleepTimerMinutesRemaining,
            onSetTimer = viewModel::setSleepTimer,
            onCancelTimer = viewModel::cancelSleepTimer
        )

        Box(Modifier.padding(horizontal = 20.dp)) { SplitWaveform(compact = true) }

        SearchBar(query = state.searchQuery, onQueryChange = viewModel::setSearchQuery)
        CategoryChips(selected = state.category, onSelect = viewModel::setCategory)

        Spacer(Modifier.height(4.dp))

        when (state.category) {
            CategoryFilter.ALL -> AllTracksContent(
                tracks = state.visibleTracks,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onPlayAll = { viewModel.playCollection(state.visibleTracks) },
                onTrackClick = { viewModel.selectTrackInCollection(state.visibleTracks, it) },
                recentCollections = viewModel.groupedByAlbum().map { it.name to it.tracks }
            )
            CategoryFilter.ARTISTS -> GroupedContentCards(
                sections = viewModel.groupedByArtist().map { it.name to it.tracks },
                isArtist = true,
                onPlayGroup = { tracks -> viewModel.playCollection(tracks) },
                emptyMessage = stringResource(R.string.empty_no_artists),
            )
            CategoryFilter.ALBUMS -> {
                val groups = viewModel.groupedByAlbum()
                GroupedContentCards(
                    sections = groups.map { "${it.name} · ${it.artist}" to it.tracks },
                    isArtist = false,
                    onPlayGroup = { tracks -> viewModel.playCollection(tracks) },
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
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        cornerRadius = 14.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
            if (active) {
                Box(
                    modifier = Modifier
                        .background(AppColors.Signal, RoundedCornerShape(10.dp))
                        .clickable { onSelect(filter) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(label, color = Color(0xFF161206), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                GlassCard(cornerRadius = 10.dp) {
                    Box(
                        modifier = Modifier
                            .clickable { onSelect(filter) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(label, color = AppColors.Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayAllButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(AppColors.Signal, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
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
    recentCollections: List<Pair<String, List<LocalTrack>>>
) {
    if (tracks.isEmpty()) { EmptyState(stringResource(R.string.empty_no_music)); return }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    text = "OUVIR AGORA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.MutedDim,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(6.dp))
                GlassCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            Text(
                                text = "Lançamentos e Biblioteca",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "${tracks.size} faixas sincronizadas",
                                fontSize = 12.sp,
                                color = AppColors.Muted
                            )
                        }
                    }
                }
            }
        }

        // --- ESTAÇÕES RECENTES DINÂMICAS ---
        if (recentCollections.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = "Estações Recentes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentCollections.take(6)) { (title, collectionTracks) ->
                            val firstTrack = collectionTracks.firstOrNull()
                            GlassCard(
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .width(110.dp)
                                    .clickable { onTrackClick(firstTrack ?: return@clickable) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    if (firstTrack != null) {
                                        AlbumArt(uri = firstTrack.contentUri, sizeDp = 94)
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(94.dp)
                                                .background(AppColors.SurfaceRaised, RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Todas as Músicas",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
                PlayAllButton(onPlayAll)
            }
        }

        items(tracks, key = { it.id }) { track ->
            TrackRow(track, currentTrackId == track.id && isPlaying, onClick = { onTrackClick(track) })
        }
    }
}

// --- CARDS PARA ÁLBUNS E ARTISTAS ---
@Composable
private fun GroupedContentCards(
    sections: List<Pair<String, List<LocalTrack>>>,
    isArtist: Boolean,
    onPlayGroup: (List<LocalTrack>) -> Unit,
    emptyMessage: String,
) {
    if (sections.isEmpty()) { EmptyState(emptyMessage); return }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(sections) { (title, tracks) ->
            val firstTrack = tracks.firstOrNull()
            GlassCard(
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlayGroup(tracks) }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isArtist) {
                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.SurfaceRaised),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = AppColors.Muted,
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                        } else {
                            if (firstTrack != null) {
                                AlbumArt(uri = firstTrack.contentUri, sizeDp = 120)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .background(AppColors.SurfaceRaised, RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = title,
                        color = AppColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tracks.size} faixas",
                        color = AppColors.Muted,
                        fontSize = 11.sp
                    )
                }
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
            GlassCard(modifier = Modifier.weight(1f), cornerRadius = 10.dp) {
                androidx.compose.foundation.text.BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.TextPrimary, fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    decorationBox = { inner ->
                        if (newName.isEmpty()) Text(stringResource(R.string.new_playlist_placeholder), color = AppColors.MutedDim, fontSize = 13.sp)
                        inner()
                    },
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(AppColors.Signal, RoundedCornerShape(10.dp))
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
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.playlists, key = { it.id }) { playlist ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(playlist.id) },
                    cornerRadius = 16.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AppColors.SurfaceRaised),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = AppColors.Signal,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                "✕",
                                color = AppColors.MutedDim,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clickable { onDeletePlaylist(playlist.id) }
                                    .padding(4.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            playlist.name,
                            color = AppColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            stringResource(R.string.category_playlists),
                            color = AppColors.Muted,
                            fontSize = 11.sp
                        )
                    }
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
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
            }
            return
        }

        if (tracks.isEmpty()) {
            EmptyState(stringResource(R.string.empty_playlist_tracks))
        } else {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) { PlayAllButton(onPlayAll) }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks, key = { it.id }) { track ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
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
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = AppColors.MutedDim, fontSize = 13.sp)
    }
}

@Composable
private fun TrackRow(track: LocalTrack, isPlaying: Boolean, onClick: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(uri = track.contentUri, sizeDp = 40)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = AppColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(track.artist, color = AppColors.Muted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(track.durationMs.toMinutesSeconds(), color = AppColors.Muted, fontSize = 11.sp)
                if (isPlaying) Text(stringResource(R.string.now_playing_track_label), color = AppColors.Signal, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun TopBarWithTimer(sleepMinutes: Int?, onSetTimer: (Int) -> Unit, onCancelTimer: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_auren),
                contentDescription = "Logo do Auren",
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "Auren",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            }
        }

        Box {
            GlassCard(cornerRadius = 10.dp) {
                Box(modifier = Modifier.clickable { menuOpen = true }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = sleepMinutes?.let { "⏱ ${it}min" } ?: "⏱ ${stringResource(R.string.sleep_timer_button)}",
                        color = if (sleepMinutes != null) AppColors.Signal else AppColors.Muted,
                        fontSize = 11.sp,
                    )
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                listOf(15, 30, 45, 60).forEach { minutes ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sleep_timer_minutes_option, minutes)) },
                        onClick = { onSetTimer(minutes); menuOpen = false },
                    )
                }
                if (sleepMinutes != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sleep_timer_cancel)) },
                        onClick = { onCancelTimer(); menuOpen = false }
                    )
                }
            }
        }
    }
}