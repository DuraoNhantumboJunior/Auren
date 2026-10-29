package com.duraojnr.auren.feature.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.feature.playlists.PlaylistsViewModel
import com.duraojnr.auren.playback.PlaybackViewModel
import com.duraojnr.auren.ui.designsystem.AppDialog
import com.duraojnr.auren.ui.designsystem.GroupedRow
import com.duraojnr.auren.ui.designsystem.RowAccessory
import com.duraojnr.auren.ui.designsystem.RowAction
import com.duraojnr.auren.ui.navigation.LocalNavigator
import com.duraojnr.auren.ui.navigation.Route
import com.duraojnr.auren.ui.theme.AppColors

/** Opens the "Add to playlist" picker for some tracks, from anywhere in the app. */
val LocalAddToPlaylist = staticCompositionLocalOf<(List<LocalTrack>) -> Unit> { {} }

/** Hosts the add-to-playlist picker once, at the app root. */
@Composable
fun AddToPlaylistHost(content: @Composable () -> Unit) {
    val playlistsViewModel: PlaylistsViewModel = viewModel()
    val playlists by playlistsViewModel.playlists.collectAsState()
    var pending by remember { mutableStateOf<List<LocalTrack>?>(null) }
    var creating by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalAddToPlaylist provides { tracks -> pending = tracks }) {
        content()
    }

    val tracks = pending ?: return
    if (creating) {
        NewPlaylistDialog(
            onCreate = { name -> playlistsViewModel.create(name, thenAdd = tracks); creating = false; pending = null },
            onDismiss = { creating = false },
        )
        return
    }
    AppDialog(
        title = stringResource(R.string.add_to_playlist),
        confirmLabel = stringResource(R.string.new_playlist_ellipsis),
        onConfirm = { creating = true },
        onDismiss = { pending = null },
        content = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    GroupedRow(
                        title = playlist.name,
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        iconTint = AppColors.Muted,
                        accessory = RowAccessory.None,
                        onClick = { playlistsViewModel.add(playlist.id, tracks); pending = null },
                    )
                }
            }
        },
    )
}

/** "New playlist" name prompt, shared by the Playlists screen and the add-to-playlist picker. */
@Composable
fun NewPlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AppDialog(
        title = stringResource(R.string.new_playlist),
        confirmLabel = stringResource(R.string.create),
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onCreate(name.trim()) },
        onDismiss = onDismiss,
        content = {
            Column {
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
            }
        },
    )
}

/**
 * The actions every song offers (long-press menu): play next, add to a
 * playlist, and jump to its album or artist. [extra] adds screen-specific
 * ones (e.g. "Remove from playlist").
 */
@Composable
fun rememberTrackActions(track: LocalTrack, extra: List<RowAction> = emptyList()): List<RowAction> {
    val playback: PlaybackViewModel = viewModel()
    val navigator = LocalNavigator.current
    val addToPlaylist = LocalAddToPlaylist.current
    val playNext = stringResource(R.string.play_next)
    val addLabel = stringResource(R.string.add_to_playlist)
    val goAlbum = stringResource(R.string.go_to_album)
    val goArtist = stringResource(R.string.go_to_artist)
    return remember(track, extra) {
        listOf(
            RowAction(playNext, Icons.Rounded.QueuePlayNext) { playback.playNext(track) },
            RowAction(addLabel, Icons.Rounded.Add) { addToPlaylist(listOf(track)) },
            RowAction(goAlbum, Icons.Rounded.Album) { navigator.push(Route.Album(track.album)) },
            RowAction(goArtist, Icons.Rounded.Person) { navigator.push(Route.Artist(track.artist)) },
        ) + extra
    }
}
