package com.duraojnr.auren.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.permissions.bluetoothPermission
import com.duraojnr.auren.permissions.notificationPermission
import com.duraojnr.auren.permissions.rememberOptionalPermissionRequest
import com.duraojnr.auren.playback.PlayerViewModel
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.components.GlassGroup
import com.duraojnr.auren.ui.components.GlassGroupScope
import com.duraojnr.auren.ui.components.GlassPiece
import com.duraojnr.auren.ui.components.LocalFloatingBarsPadding
import com.duraojnr.auren.ui.components.rememberReduceMotion
import com.duraojnr.auren.ui.discover.DiscoverScreen
import com.duraojnr.auren.ui.discover.VideoPlaybackState
import com.duraojnr.auren.ui.library.LibraryScreen
import com.duraojnr.auren.ui.nowplaying.NowPlayingScreen
import com.duraojnr.auren.ui.playlists.PlaylistsScreen
import com.duraojnr.auren.ui.settings.SettingsScreen
import com.duraojnr.auren.ui.theme.AppColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private enum class Tab(val labelRes: Int, val icon: ImageVector) {
    LIBRARY(R.string.nav_library, Icons.Rounded.LibraryMusic),
    PLAYLISTS(R.string.nav_playlists, Icons.AutoMirrored.Rounded.PlaylistPlay),
    DISCOVER(R.string.nav_discover, Icons.Rounded.Explore),
}

/** Same key on both ends lets the album art grow from the mini-player into Now Playing. */
private const val NOW_PLAYING_ART_KEY = "now-playing-art"

/** From this width (tablets, foldables, phones in landscape) navigation moves to a side rail. */
private val WideLayoutMinWidth = 600.dp
private val RailWidth = 80.dp
private val RailMargin = 12.dp
/** Comfortable reading width — lists don't stretch edge to edge on big screens. */
private val MaxContentWidth = 840.dp
private val MaxMiniPlayerWidth = 600.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MainScaffold(
    startWithNowPlaying: Boolean = false,
    onNowPlayingConsumed: () -> Unit = {}
) {
    var tab by rememberSaveable { mutableStateOf(Tab.LIBRARY) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }

    val viewModel: PlayerViewModel = viewModel()
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }
    val inPip by VideoPlaybackState.isInPip
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    var barsHeight by remember { mutableStateOf(0.dp) }

    LaunchedEffect(Unit) { viewModel.loadLibrary() }

    LaunchedEffect(startWithNowPlaying) {
        if (startWithNowPlaying) {
            showNowPlaying = true
            onNowPlayingConsumed()
        }
    }

    // Permissões opcionais pedidas no momento em que fazem falta
    val requestNotifications = rememberOptionalPermissionRequest(notificationPermission())
    val requestBluetooth = rememberOptionalPermissionRequest(bluetoothPermission()) { granted ->
        if (granted) viewModel.refreshOutputs()
    }
    LaunchedEffect(state.isPlaying) { if (state.isPlaying) requestNotifications() }
    LaunchedEffect(showSettings, showNowPlaying) { if (showSettings || showNowPlaying) requestBluetooth() }

    // Voltar do sistema: fecha as Definições, depois regressa à Biblioteca antes de sair da app
    BackHandler(enabled = tab != Tab.LIBRARY) { tab = Tab.LIBRARY }
    BackHandler(enabled = showSettings) { showSettings = false }

    val openSettings = { showSettings = true }
    val selectTab = { t: Tab -> tab = t; showSettings = false }

    SharedTransitionLayout(Modifier.fillMaxSize()) {
        val sharedScope = this
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Em PiP a janela é pequena e mostra só o vídeo: nunca usa o layout largo
            val wide = maxWidth >= WideLayoutMinWidth && !inPip
            val contentStart = if (wide) RailWidth + RailMargin * 2 else 0.dp

            // Tudo o que está por baixo do vidro (fundo + conteúdo) é a fonte do blur
            Box(
                Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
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

                // Camada de conteúdo: passa POR BAIXO da navegação flutuante. Os ecrãs
                // somam LocalFloatingBarsPadding ao fundo das listas.
                CompositionLocalProvider(LocalFloatingBarsPadding provides if (inPip) 0.dp else barsHeight) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(start = contentStart),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .widthIn(max = if (inPip) Dp.Unspecified else MaxContentWidth)
                                .fillMaxWidth()
                        ) {
                            if (showSettings) {
                                SettingsScreen(
                                    outputs = state.availableOutputs,
                                    selectedOutput = state.selectedOutput,
                                    onSelectOutput = viewModel::selectOutput,
                                    onBack = { showSettings = false },
                                )
                            } else {
                                when (tab) {
                                    Tab.LIBRARY -> LibraryScreen(viewModel = viewModel, onOpenSettings = openSettings)
                                    Tab.PLAYLISTS -> PlaylistsScreen(viewModel = viewModel, onOpenSettings = openSettings)
                                    Tab.DISCOVER -> DiscoverScreen(onOpenSettings = openSettings)
                                }
                            }
                        }
                    }
                }
            }

            // Camada de navegação (vidro) — em PiP a janela mostra só o vídeo do Descobrir
            if (!inPip) {
                // Efeito de borda: o conteúdo dissolve-se no fundo antes de passar sob o vidro
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(barsHeight + 32.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, AppColors.Bg.copy(alpha = 0.85f))))
                )

                val track = state.currentTrack
                val miniPlayer: @Composable GlassGroupScope.(Modifier) -> Unit = { pieceModifier ->
                    AnimatedVisibility(
                        visible = track != null && !showNowPlaying,
                        enter = if (reduceMotion) EnterTransition.None else fadeIn(),
                        exit = if (reduceMotion) ExitTransition.None else fadeOut(),
                    ) {
                        if (track != null) {
                            MiniPlayer(
                                track = track,
                                isPlaying = state.isPlaying,
                                reduceMotion = reduceMotion,
                                artModifier = sharedArt(sharedScope, this, enabled = !reduceMotion),
                                modifier = pieceModifier,
                                onClick = { showNowPlaying = true },
                                onTogglePlay = viewModel::togglePlayPause,
                            )
                        }
                    }
                }

                if (wide) {
                    // Barra lateral de vidro, flutuante e centrada na vertical
                    GlassGroup(
                        hazeState = hazeState,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .systemBarsPadding()
                            .padding(start = RailMargin),
                    ) {
                        NavRail(current = tab.takeUnless { showSettings }, reduceMotion = reduceMotion, onSelect = selectTab)
                    }
                    // Mini player no fundo da coluna de conteúdo
                    GlassGroup(
                        hazeState = hazeState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = contentStart)
                            .widthIn(max = MaxMiniPlayerWidth)
                            .fillMaxWidth()
                            .onSizeChanged { barsHeight = with(density) { it.height.toDp() } },
                    ) {
                        miniPlayer(Modifier.navigationBarsPadding().padding(horizontal = 12.dp).padding(bottom = 12.dp))
                    }
                } else {
                    // Mini player e abas são vidros vizinhos: um só grupo, uma só passagem de blur
                    GlassGroup(
                        hazeState = hazeState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .onSizeChanged { barsHeight = with(density) { it.height.toDp() } },
                    ) {
                        Column {
                            miniPlayer(Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp))
                            BottomNavBar(current = tab.takeUnless { showSettings }, reduceMotion = reduceMotion, onSelect = selectTab)
                        }
                    }
                }
            }

            // Now Playing expande a partir do mini player (a capa cresce até ao lugar final)
            AnimatedVisibility(
                visible = showNowPlaying && !inPip,
                enter = if (reduceMotion) EnterTransition.None else fadeIn() + slideInVertically { it / 6 },
                exit = if (reduceMotion) ExitTransition.None else fadeOut() + slideOutVertically { it / 6 },
            ) {
                NowPlayingScreen(
                    track = state.currentTrack,
                    queue = state.queue,
                    isPlaying = state.isPlaying,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    outputs = state.availableOutputs,
                    selectedOutput = state.selectedOutput,
                    sleepMinutes = state.sleepTimerMinutesRemaining,
                    artModifier = sharedArt(sharedScope, this, enabled = !reduceMotion),
                    onTogglePlay = viewModel::togglePlayPause,
                    onNext = viewModel::next,
                    onPrevious = viewModel::previous,
                    onSeek = viewModel::seekTo,
                    onSelectOutput = viewModel::selectOutput,
                    onSelectFromQueue = { viewModel.selectTrackInCollection(state.queue, it) },
                    onSetTimer = viewModel::setSleepTimer,
                    onCancelTimer = viewModel::cancelSleepTimer,
                    onMinimize = { showNowPlaying = false },
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun sharedArt(
    sharedScope: SharedTransitionScope,
    visibilityScope: AnimatedVisibilityScope,
    enabled: Boolean,
): Modifier {
    if (!enabled) return Modifier
    return with(sharedScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(NOW_PLAYING_ART_KEY),
            animatedVisibilityScope = visibilityScope,
        )
    }
}

@Composable
private fun pressScaleModifier(interactionSource: MutableInteractionSource, reduceMotion: Boolean): Modifier {
    if (reduceMotion) return Modifier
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
private fun GlassGroupScope.MiniPlayer(
    track: LocalTrack,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    artModifier: Modifier,
    modifier: Modifier,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    GlassPiece(
        key = "mini-player",
        cornerRadius = null, // cápsula: peça flutuante junto à borda do ecrã
        modifier = modifier
            .fillMaxWidth()
            .then(pressScaleModifier(interactionSource, reduceMotion))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Concêntrico com a cápsula (60/2 − 8 de margem = 22 = metade da capa): disco
            AlbumArt(uri = track.contentUri, sizeDp = 44, modifier = artModifier, shape = CircleShape)

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onTogglePlay) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AppColors.TextPrimary.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassGroupScope.BottomNavBar(current: Tab?, reduceMotion: Boolean, onSelect: (Tab) -> Unit) {
    GlassPiece(
        key = "tab-bar",
        cornerRadius = null,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.entries.forEach { t ->
                TabItem(t, active = t == current, reduceMotion = reduceMotion, onSelect = onSelect, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Side rail for wide screens — same tabs, same behaviour, vertical glass capsule. */
@Composable
private fun GlassGroupScope.NavRail(current: Tab?, reduceMotion: Boolean, onSelect: (Tab) -> Unit) {
    GlassPiece(key = "nav-rail", cornerRadius = null, modifier = Modifier.width(RailWidth)) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Tab.entries.forEach { t ->
                TabItem(
                    t,
                    active = t == current,
                    reduceMotion = reduceMotion,
                    onSelect = onSelect,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                )
            }
        }
    }
}

@Composable
private fun TabItem(t: Tab, active: Boolean, reduceMotion: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(pressScaleModifier(interactionSource, reduceMotion))
            .selectable(
                selected = active,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
            ) { onSelect(t) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Selecionado = contraste máximo, não cor de destaque (o âmbar fica para a ação principal)
        Icon(
            imageVector = t.icon,
            contentDescription = null,
            tint = if (active) AppColors.TextPrimary else AppColors.Muted,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(t.labelRes),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) AppColors.TextPrimary else AppColors.Muted,
            maxLines = 1,
        )
    }
}
