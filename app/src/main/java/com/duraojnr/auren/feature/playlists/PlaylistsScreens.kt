package com.duraojnr.auren.feature.playlists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.PlaylistEntity
import com.duraojnr.auren.feature.common.NewPlaylistDialog
import com.duraojnr.auren.feature.common.rememberTrackActions
import com.duraojnr.auren.feature.library.LibraryViewModel
import com.duraojnr.auren.playback.PlaybackViewModel
import com.duraojnr.auren.ui.designsystem.AppDialog
import com.duraojnr.auren.ui.designsystem.BarAction
import com.duraojnr.auren.ui.designsystem.EmptyState
import com.duraojnr.auren.ui.designsystem.GroupedRow
import com.duraojnr.auren.ui.designsystem.InsetGroupedSection
import com.duraojnr.auren.ui.designsystem.ListRow
import com.duraojnr.auren.ui.designsystem.ListRowLeadingShape
import com.duraojnr.auren.ui.designsystem.ListRowLeadingSize
import com.duraojnr.auren.ui.designsystem.LocalFloatingBarsPadding
import com.duraojnr.auren.ui.designsystem.PlayShuffleButtons
import com.duraojnr.auren.ui.designsystem.PrimaryButton
import com.duraojnr.auren.ui.designsystem.RowAccessory
import com.duraojnr.auren.ui.designsystem.RowAction
import com.duraojnr.auren.ui.designsystem.ScreenScaffold
import com.duraojnr.auren.ui.designsystem.TrackRow
import com.duraojnr.auren.ui.designsystem.floatingListPadding
import com.duraojnr.auren.ui.designsystem.largeTitle
import com.duraojnr.auren.ui.designsystem.rememberCollapsed
import com.duraojnr.auren.ui.navigation.LocalNavigator
import com.duraojnr.auren.ui.navigation.Route
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun PlaylistsScreen() {
    val viewModel: PlaylistsViewModel = viewModel()
    val navigator = LocalNavigator.current
    val playlists by viewModel.playlists.collectAsState()
    val counts by viewModel.trackCounts.collectAsState()
    var creating by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }
    val listState = rememberLazyListState()
    val title = stringResource(R.string.category_playlists)
    val deleteLabel = stringResource(R.string.delete)

    if (creating) {
        NewPlaylistDialog(onCreate = { viewModel.create(it); creating = false }, onDismiss = { creating = false })
    }
    pendingDelete?.let { playlist ->
        AppDialog(
            title = stringResource(R.string.delete_playlist_title, playlist.name),
            text = stringResource(R.string.delete_playlist_body),
            confirmLabel = deleteLabel,
            destructive = true,
            onConfirm = { viewModel.delete(playlist.id); pendingDelete = null },
            onDismiss = { pendingDelete = null },
        )
    }

    ScreenScaffold(title = title, collapsed = rememberCollapsed(listState), onBack = { navigator.pop() }) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            largeTitle(title)
            // A ação de criar vive no contexto onde faz sentido: no topo da própria lista
            item(key = "new") {
                InsetGroupedSection(Modifier.padding(bottom = 8.dp)) {
                    GroupedRow(
                        title = stringResource(R.string.new_playlist_ellipsis),
                        icon = Icons.Rounded.Add,
                        accessory = RowAccessory.None,
                        onClick = { creating = true },
                    )
                }
            }
            if (playlists.isEmpty()) {
                item(key = "empty") { EmptyHint(stringResource(R.string.empty_no_playlists)) }
            }
            items(playlists, key = { it.id }) { playlist ->
                val count = counts[playlist.id] ?: 0
                ListRow(
                    title = playlist.name,
                    subtitle = pluralStringResource(R.plurals.track_count, count, count),
                    onClick = { navigator.push(Route.Playlist(playlist.id)) },
                    actions = listOf(
                        RowAction(deleteLabel, Icons.Rounded.DeleteOutline, destructive = true, swipe = true) { pendingDelete = playlist },
                    ),
                    leading = { PlaylistIcon() },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = AppColors.Muted, modifier = Modifier.padding(end = 8.dp)) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistIcon(size: Int = ListRowLeadingSize) {
    Box(
        modifier = Modifier.size(size.dp).clip(ListRowLeadingShape).background(AppColors.SurfaceRaised),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = AppColors.Muted)
    }
}

@Composable
private fun EmptyHint(text: String) {
    androidx.compose.material3.Text(
        text,
        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
        color = AppColors.Muted,
        modifier = Modifier.padding(16.dp),
    )
}

@Composable
fun PlaylistScreen(playlistId: Long) {
    val viewModel: PlaylistsViewModel = viewModel()
    val library: LibraryViewModel = viewModel()
    val playback: PlaybackViewModel = viewModel()
    val navigator = LocalNavigator.current
    val playlists by viewModel.playlists.collectAsState()
    val tracks by remember(playlistId) { viewModel.tracks(playlistId) }.collectAsState(initial = emptyList())
    val allTracks by library.tracks.collectAsState()
    val playbackState by playback.uiState.collectAsState()
    val name = playlists.firstOrNull { it.id == playlistId }?.name.orEmpty()

    var picking by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(setOf<Long>()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val undoLabel = stringResource(R.string.undo)
    val removeLabel = stringResource(R.string.remove)
    val listState = rememberLazyListState()
    val scrolled = rememberCollapsed(listState)
    val countText = pluralStringResource(R.plurals.track_count, tracks.size, tracks.size)

    val exitPicking = { picking = false; selectedIds = emptySet() }
    BackHandler(enabled = picking) { exitPicking() }

    fun removeWithUndo(track: LocalTrack) {
        viewModel.remove(playlistId, track)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.playlist_track_removed, track.title),
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoRemove()
        }
    }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(
            // Em modo de seleção o título diz onde estás: quantas faixas escolheste
            title = if (picking) pluralStringResource(R.plurals.selected_count, selectedIds.size, selectedIds.size) else name,
            collapsed = picking || scrolled,
            onBack = { if (picking) exitPicking() else navigator.pop() },
            actions = {
                if (picking) {
                    // Ação principal do ecrã: separada e destacada
                    BarAction(Icons.Rounded.Check, stringResource(R.string.done), tint = AppColors.Signal, onClick = {
                        if (selectedIds.isNotEmpty()) viewModel.add(playlistId, allTracks.filter { it.id in selectedIds })
                        exitPicking()
                    })
                } else {
                    BarAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.add_tracks), onClick = { picking = true })
                }
            },
        ) { padding ->
            when {
                picking -> {
                    val pickable = remember(allTracks, tracks) { allTracks.filter { c -> tracks.none { it.id == c.id } } }
                    LazyColumn(
                        state = listState,
                        contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(pickable, key = { it.id }) { track ->
                            val checked = track.id in selectedIds
                            ListRow(
                                title = track.title,
                                subtitle = track.artist,
                                role = Role.Checkbox,
                                onClick = { selectedIds = if (checked) selectedIds - track.id else selectedIds + track.id },
                                leading = {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = AppColors.TextPrimary,
                                            checkmarkColor = AppColors.Bg,
                                            uncheckedColor = AppColors.Muted,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
                tracks.isEmpty() -> EmptyState(stringResource(R.string.empty_playlist_tracks)) {
                    PrimaryButton(text = stringResource(R.string.add_tracks), onClick = { picking = true }, icon = Icons.Rounded.Add)
                }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = floatingListPadding(top = padding.calculateTopPadding()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    largeTitle(name, countText)
                    item(key = "play-shuffle") {
                        PlayShuffleButtons(onPlay = { playback.play(tracks) }, onShuffle = { playback.shuffle(tracks) })
                    }
                    items(tracks, key = { it.id }) { track ->
                        val remove = RowAction(removeLabel, Icons.Rounded.RemoveCircleOutline, destructive = true, swipe = true) { removeWithUndo(track) }
                        TrackRow(
                            track = track,
                            isCurrent = track.id == playbackState.currentTrack?.id,
                            onClick = { playback.play(tracks, track) },
                            actions = rememberTrackActions(track, extra = listOf(remove)),
                        )
                    }
                }
            }
        }
        SnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter).padding(bottom = LocalFloatingBarsPadding.current),
        )
    }
}
