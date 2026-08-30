package com.duraojnr.auren.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

private enum class Tab { PLAYER, DISCOVER, SETTINGS }

@Composable
fun MainScaffold(startWithNowPlaying: Boolean = false, onNowPlayingConsumed: () -> Unit = {}) {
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
        // Fundo com um gradiente radial muito subtil — quase impercetível,
        // tal como o Apple Music, em vez de um preto/cinza totalmente chapado.
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(AppColors.SurfaceRaised.copy(alpha = 0.35f), AppColors.Bg),
                    radius = 900f,
                ),
            ),
        )

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).hazeSource(hazeState)) {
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
            BottomNavBar(hazeState = hazeState, current = tab, onSelect = { tab = it })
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

/** Ligeiro "encolher" ao tocar — mais próximo do toque do iOS do que o ripple do Material. */
@Composable
private fun pressScaleModifier(interactionSource: androidx.compose.foundation.interaction.InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "press-scale")
    return Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
private fun MiniPlayer(hazeState: HazeState, track: LocalTrack?, isPlaying: Boolean, onClick: () -> Unit, onTogglePlay: () -> Unit) {
    if (track == null) return
    val interactionSource = remember { MutableInteractionSource() }
    HazeGlassBar(
        hazeState = hazeState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 6.dp)
            .then(pressScaleModifier(interactionSource))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        cornerRadius = 16.dp,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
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
}

@Composable
private fun BottomNavBar(hazeState: HazeState, current: Tab, onSelect: (Tab) -> Unit) {
    val items = listOf(
        Tab.PLAYER to stringResource(R.string.nav_player),
        Tab.DISCOVER to stringResource(R.string.nav_discover),
        Tab.SETTINGS to stringResource(R.string.nav_settings),
    )
    HazeGlassBar(
        hazeState = hazeState,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp),
        cornerRadius = 20.dp,
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
            items.forEach { (t, label) ->
                val active = t == current
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(pressScaleModifier(interactionSource))
                        .clickable(interactionSource = interactionSource, indication = null) { onSelect(t) },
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
}