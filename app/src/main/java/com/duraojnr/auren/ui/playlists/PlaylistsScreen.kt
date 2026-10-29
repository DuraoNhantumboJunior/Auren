package com.duraojnr.auren.ui.playlists

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
import com.duraojnr.auren.playback.PlayerViewModel
import com.duraojnr.auren.ui.components.AppDialog
import com.duraojnr.auren.ui.components.EmptyState
import com.duraojnr.auren.ui.components.ListRow
import com.duraojnr.auren.ui.components.ListRowLeadingShape
import com.duraojnr.auren.ui.components.ListRowLeadingSize
import com.duraojnr.auren.ui.components.LocalFloatingBarsPadding
import com.duraojnr.auren.ui.components.PlayAllButton
import com.duraojnr.auren.ui.components.PrimaryButton
import com.duraojnr.auren.ui.components.ScreenTopBar
import com.duraojnr.auren.ui.components.SettingsAction
import com.duraojnr.auren.ui.components.TrackRow
import com.duraojnr.auren.ui.components.floatingListPadding
import com.duraojnr.auren.ui.components.topScrollEdge
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun PlaylistsScreen(
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()

    val openId = state.selectedPlaylistId
    if (openId != null) {
        PlaylistDetail(
            playlistName = state.playlists.firstOrNull { it.id == openId }?.name ?: "",
            tracks = state.playlistTracks,
            allTracks = state.allTracks,
            currentTrackId = state.currentTrack?.id,
            onBack = viewModel::closePlaylist,
            onPlayAll = { viewModel.playCollection(state.playlistTracks) },
            onTrackClick = { viewModel.selectTrackInCollection(state.playlistTracks, it) },
            onRemove = { viewModel.removeFromPlaylist(openId, it) },
            onUndoRemove = viewModel::undoRemoveFromPlaylist,
            onAddTracks = { viewModel.addTracksToPlaylist(openId, it) },
        )
        return
    }

    var creating by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PlaylistEntity?>(null) }

    if (creating) {
        CreatePlaylistDialog(
            onCreate = { viewModel.createPlaylist(it); creating = false },
            onDismiss = { creating = false },
        )
    }

    pendingDelete?.let { playlist ->
        AppDialog(
            title = stringResource(R.string.delete_playlist_title, playlist.name),
            text = stringResource(R.string.delete_playlist_body),
            confirmLabel = stringResource(R.string.delete),
            destructive = true,
            onConfirm = { viewModel.deletePlaylist(playlist.id); pendingDelete = null },
            onDismiss = { pendingDelete = null },
        )
    }

    Column(modifier.fillMaxSize().background(AppColors.Bg)) {
        ScreenTopBar(
            title = stringResource(R.string.nav_playlists),
            large = true,
            actions = {
                // A ação principal vive no contexto onde faz sentido: aqui, não na barra de abas
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.new_playlist), tint = AppColors.Signal)
                }
                SettingsAction(onOpenSettings)
            },
        )

        if (state.playlists.isEmpty()) {
            EmptyState(stringResource(R.string.empty_no_playlists)) {
                PrimaryButton(text = stringResource(R.string.new_playlist), onClick = { creating = true }, icon = Icons.Rounded.Add)
            }
            return@Column
        }

        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.topScrollEdge(listState.canScrollBackward),
            contentPadding = floatingListPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.playlists, key = { it.id }) { playlist ->
                ListRow(
                    title = playlist.name,
                    subtitle = null,
                    onClick = { viewModel.openPlaylist(playlist.id) },
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(ListRowLeadingSize.dp)
                                .clip(ListRowLeadingShape)
                                .background(AppColors.SurfaceRaised),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = AppColors.Muted)
                        }
                    },
                    trailing = {
                        // Ações secundárias num menu que nasce da própria linha
                        PlaylistOverflowMenu(onDelete = { pendingDelete = playlist })
                    },
                )
            }
        }
    }
}

@Composable
private fun PlaylistOverflowMenu(onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options), tint = AppColors.Muted)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = MaterialTheme.shapes.large,
            containerColor = AppColors.Surface,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_playlist_action), style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                colors = MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error,
                ),
                onClick = { open = false; onDelete() },
            )
        }
    }
}

@Composable
private fun CreatePlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AppDialog(
        title = stringResource(R.string.new_playlist),
        confirmLabel = stringResource(R.string.create),
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onCreate(name.trim()) },
        onDismiss = onDismiss,
        content = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                placeholder = { Text(stringResource(R.string.new_playlist_placeholder)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.TextPrimary,
                    cursorColor = AppColors.TextPrimary,
                ),
            )
        },
    )
}

@Composable
private fun PlaylistDetail(
    playlistName: String,
    tracks: List<LocalTrack>,
    allTracks: List<LocalTrack>,
    currentTrackId: Long?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (LocalTrack) -> Unit,
    onRemove: (LocalTrack) -> Unit,
    onUndoRemove: () -> Unit,
    onAddTracks: (List<LocalTrack>) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val undoLabel = stringResource(R.string.undo)

    val exitPicking = { picking = false; selectedIds = emptySet() }

    // Voltar do sistema: sai do modo de seleção, depois fecha a playlist
    BackHandler { if (picking) exitPicking() else onBack() }

    val removeWithUndo: (LocalTrack) -> Unit = { track ->
        onRemove(track)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.playlist_track_removed, track.title),
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndoRemove()
        }
    }

    Box(Modifier.fillMaxSize().background(AppColors.Bg)) {
        Column(Modifier.fillMaxSize()) {
            ScreenTopBar(
                // Em modo de seleção o título diz onde estás: quantas faixas escolheste
                title = if (picking) {
                    pluralStringResource(R.plurals.selected_count, selectedIds.size, selectedIds.size)
                } else {
                    playlistName
                },
                onBack = { if (picking) exitPicking() else onBack() },
                actions = {
                    if (picking) {
                        // Ação principal do ecrã: separada e destacada (âmbar)
                        IconButton(onClick = {
                            if (selectedIds.isNotEmpty()) onAddTracks(allTracks.filter { it.id in selectedIds })
                            exitPicking()
                        }) {
                            Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.done), tint = AppColors.Signal)
                        }
                    } else {
                        IconButton(onClick = { picking = true }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = stringResource(R.string.add_tracks),
                                tint = AppColors.TextPrimary,
                            )
                        }
                    }
                },
            )

            val listState = rememberLazyListState()
            when {
                picking -> {
                    val pickable = allTracks.filter { candidate -> tracks.none { it.id == candidate.id } }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.topScrollEdge(listState.canScrollBackward),
                        contentPadding = floatingListPadding(),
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
                    modifier = Modifier.topScrollEdge(listState.canScrollBackward),
                    contentPadding = floatingListPadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Row(Modifier.padding(vertical = 8.dp)) { PlayAllButton(onPlayAll) }
                    }
                    items(tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = currentTrackId == track.id,
                            onClick = { onTrackClick(track) },
                            trailing = {
                                IconButton(onClick = { removeWithUndo(track) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.remove_from_playlist),
                                        tint = AppColors.Muted,
                                    )
                                }
                            },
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
