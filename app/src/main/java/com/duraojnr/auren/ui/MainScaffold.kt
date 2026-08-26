package com.duraojnr.auren.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.discover.DiscoverScreen
import com.duraojnr.auren.ui.nowplaying.NowPlayingScreen
import com.duraojnr.auren.ui.player.PlayerScreen
import com.duraojnr.auren.ui.theme.AppColors
import com.duraojnr.auren.playback.PlayerViewModel

private enum class Tab { PLAYER, DISCOVER }

@Composable
fun MainScaffold() {
    var tab by remember { mutableStateOf(Tab.PLAYER) }
    var showNowPlaying by remember { mutableStateOf(false) }

    val viewModel: PlayerViewModel = viewModel()
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadLibrary() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(AppColors.Bg)) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.PLAYER -> PlayerScreen(viewModel = viewModel)
                    Tab.DISCOVER -> DiscoverScreen()
                }
            }
            if (state.currentTrack != null) {
                MiniPlayer(
                    track = state.currentTrack,
                    isPlaying = state.isPlaying,
                    onClick = { showNowPlaying = true },
                    onTogglePlay = viewModel::togglePlayPause,
                )
            }
            BottomNavBar(current = tab, onSelect = { tab = it })
        }

        if (showNowPlaying) {
            NowPlayingScreen(
                track = state.currentTrack,
                queue = state.queue,
                isPlaying = state.isPlaying,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                outputs = state.availableOutputs,
                selectedOutput = state.selectedOutput,
                onTogglePlay = viewModel::togglePlayPause,
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                onSeek = viewModel::seekTo,
                onSelectOutput = viewModel::selectOutput,
                onSelectFromQueue = { viewModel.selectTrackInCollection(state.queue, it) },
                onMinimize = { showNowPlaying = false },
            )
        }
    }
}

@Composable
private fun MiniPlayer(track: LocalTrack?, isPlaying: Boolean, onClick: () -> Unit, onTogglePlay: () -> Unit) {
    if (track == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 6.dp)
            .background(AppColors.SurfaceRaised, RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(uri = track.contentUri, sizeDp = 40)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = AppColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(track.artist, color = AppColors.MutedDim, fontSize = 11.sp)
        }
        Text(
            text = if (isPlaying) "⏸" else "▶",
            color = AppColors.Signal,
            fontSize = 18.sp,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onTogglePlay() },
        )
    }
}

@Composable
private fun BottomNavBar(current: Tab, onSelect: (Tab) -> Unit) {
    val items = listOf(
        Tab.PLAYER to stringResource(R.string.nav_player),
        Tab.DISCOVER to stringResource(R.string.nav_discover),
    )
    Row(
        modifier = Modifier.fillMaxWidth().border(1.dp, AppColors.Line).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 20.dp),
    ) {
        items.forEach { (t, label) ->
            val active = t == current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(t) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.height(3.dp).width(if (active) 26.dp else 6.dp)
                        .background(
                            color = if (!active) AppColors.SurfaceRaised else if (t == Tab.PLAYER) AppColors.Signal else AppColors.ChannelB,
                            shape = RoundedCornerShape(50),
                        ),
                )
                Spacer(Modifier.height(6.dp))
                Text(label, color = if (active) AppColors.TextPrimary else AppColors.MutedDim, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}