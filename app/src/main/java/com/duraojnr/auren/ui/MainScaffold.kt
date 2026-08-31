package com.duraojnr.auren.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.playback.PlayerViewModel
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.components.HazeGlassBar
import com.duraojnr.auren.ui.discover.DiscoverScreen
import com.duraojnr.auren.ui.nowplaying.NowPlayingScreen
import com.duraojnr.auren.ui.player.PlayerScreen
import com.duraojnr.auren.ui.settings.SettingsScreen
import com.duraojnr.auren.ui.theme.AppColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private enum class Tab(val labelRes: Int, val icon: ImageVector) {
    PLAYER(R.string.nav_player, Icons.Rounded.LibraryMusic),
    DISCOVER(R.string.nav_discover, Icons.Rounded.Explore),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun MainScaffold(
    startWithNowPlaying: Boolean = false,
    onNowPlayingConsumed: () -> Unit = {}
) {
    var tab by remember { mutableStateOf(Tab.PLAYER) }
    var showNowPlaying by remember { mutableStateOf(false) }

    val viewModel: PlayerViewModel = viewModel()
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }

    LaunchedEffect(Unit) { viewModel.loadLibrary() }

    LaunchedEffect(startWithNowPlaying) {
        if (startWithNowPlaying) {
            showNowPlaying = true
            onNowPlayingConsumed()
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Fundo estilo Apple Music: Gradiente sutil em camadas
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppColors.SurfaceRaised.copy(alpha = 0.25f),
                            AppColors.Bg
                        ),
                        radius = 1200f,
                    )
                )
        )

        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    .hazeSource(hazeState)
            ) {
                when (tab) {
                    Tab.PLAYER -> PlayerScreen(viewModel = viewModel)
                    Tab.DISCOVER -> DiscoverScreen()
                    Tab.SETTINGS -> SettingsScreen(
                        outputs = state.availableOutputs,
                        selectedOutput = state.selectedOutput,
                        onSelectOutput = viewModel::selectOutput,
                    )
                }
            }

            if (state.currentTrack != null) {
                MiniPlayer(
                    hazeState = hazeState,
                    track = state.currentTrack,
                    isPlaying = state.isPlaying,
                    onClick = { showNowPlaying = true },
                    onTogglePlay = viewModel::togglePlayPause,
                )
            }

            BottomNavBar(
                hazeState = hazeState,
                current = tab,
                onSelect = { tab = it }
            )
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
private fun pressScaleModifier(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        label = "press-scale"
    )
    return Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun MiniPlayer(
    hazeState: HazeState,
    track: LocalTrack?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit
) {
    if (track == null) return
    val interactionSource = remember { MutableInteractionSource() }

    HazeGlassBar(
        hazeState = hazeState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp)
            .then(pressScaleModifier(interactionSource))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        cornerRadius = 18.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(uri = track.contentUri, sizeDp = 44)

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = AppColors.MutedDim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AppColors.SurfaceRaised.copy(alpha = 0.6f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTogglePlay
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = AppColors.Signal,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    hazeState: HazeState,
    current: Tab,
    onSelect: (Tab) -> Unit
) {
    HazeGlassBar(
        hazeState = hazeState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        cornerRadius = 24.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.values().forEach { t ->
                val active = t == current
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(pressScaleModifier(interactionSource))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = t.icon,
                        contentDescription = stringResource(t.labelRes),
                        tint = if (active) AppColors.Signal else AppColors.MutedDim,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(t.labelRes),
                        color = if (active) AppColors.TextPrimary else AppColors.MutedDim,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}