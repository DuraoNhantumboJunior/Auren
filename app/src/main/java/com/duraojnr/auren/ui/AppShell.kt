package com.duraojnr.auren.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import com.duraojnr.auren.feature.common.AddToPlaylistHost
import com.duraojnr.auren.feature.discover.DiscoverScreen
import com.duraojnr.auren.feature.discover.VideoPlaybackState
import com.duraojnr.auren.feature.library.AlbumScreen
import com.duraojnr.auren.feature.library.AlbumsScreen
import com.duraojnr.auren.feature.library.ArtistScreen
import com.duraojnr.auren.feature.library.ArtistsScreen
import com.duraojnr.auren.feature.library.LibraryHomeScreen
import com.duraojnr.auren.feature.library.SongsScreen
import com.duraojnr.auren.feature.nowplaying.NowPlayingScreen
import com.duraojnr.auren.feature.playlists.PlaylistScreen
import com.duraojnr.auren.feature.playlists.PlaylistsScreen
import com.duraojnr.auren.feature.search.SearchScreen
import com.duraojnr.auren.feature.settings.SettingsScreen
import com.duraojnr.auren.permissions.bluetoothPermission
import com.duraojnr.auren.permissions.notificationPermission
import com.duraojnr.auren.permissions.rememberOptionalPermissionRequest
import com.duraojnr.auren.playback.PlaybackViewModel
import com.duraojnr.auren.ui.designsystem.AlbumArt
import com.duraojnr.auren.ui.designsystem.GlassGroup
import com.duraojnr.auren.ui.designsystem.GlassGroupScope
import com.duraojnr.auren.ui.designsystem.GlassPiece
import com.duraojnr.auren.ui.designsystem.LocalFloatingBarsPadding
import com.duraojnr.auren.ui.designsystem.rememberReduceMotion
import com.duraojnr.auren.ui.navigation.AppTab
import com.duraojnr.auren.ui.navigation.LocalNavigator
import com.duraojnr.auren.ui.navigation.NavHost
import com.duraojnr.auren.ui.navigation.Navigator
import com.duraojnr.auren.ui.navigation.Route
import com.duraojnr.auren.ui.theme.AppColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

private val AppTab.labelRes: Int
    get() = when (this) {
        AppTab.LIBRARY -> R.string.nav_library
        AppTab.DISCOVER -> R.string.nav_discover
        AppTab.SEARCH -> R.string.nav_search
    }

private val AppTab.icon: ImageVector
    get() = when (this) {
        AppTab.LIBRARY -> Icons.Rounded.LibraryMusic
        AppTab.DISCOVER -> Icons.Rounded.Explore
        AppTab.SEARCH -> Icons.Rounded.Search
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
private val TabBarHeight = 64.dp

/**
 * The app's frame: one navigation stack per tab, the floating glass
 * navigation layer (tab bar + mini-player, or a side rail on wide screens)
 * and Now Playing as a draggable sheet.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppShell(
    startWithNowPlaying: Boolean = false,
    onNowPlayingConsumed: () -> Unit = {}
) {
    val navigator = rememberSaveable(saver = Navigator.Saver) { Navigator.initial() }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }

    val playback: PlaybackViewModel = viewModel()
    val state by playback.uiState.collectAsState()
    val hazeState = remember { HazeState() }
    val inPip by VideoPlaybackState.isInPip
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var barsHeight by remember { mutableStateOf(0.dp) }

    LaunchedEffect(startWithNowPlaying) {
        if (startWithNowPlaying) {
            showNowPlaying = true
            onNowPlayingConsumed()
        }
    }

    // Permissões opcionais pedidas no momento em que fazem falta
    val requestNotifications = rememberOptionalPermissionRequest(notificationPermission())
    val requestBluetooth = rememberOptionalPermissionRequest(bluetoothPermission()) { granted ->
        if (granted) playback.refreshOutputs()
    }
    LaunchedEffect(state.isPlaying) { if (state.isPlaying) requestNotifications() }
    LaunchedEffect(navigator.current, showNowPlaying) {
        if (navigator.current == Route.Settings || showNowPlaying) requestBluetooth()
    }

    // Na raiz de outra aba, Voltar regressa à Biblioteca antes de sair da app
    // (o NavHost trata de Voltar dentro de cada pilha)
    BackHandler(enabled = !navigator.canPop && navigator.tab != AppTab.LIBRARY) { navigator.selectTab(AppTab.LIBRARY) }

    // Now Playing como sheet: arrasta-se para baixo para fechar; a app recua por trás
    val sheetOffset = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(showNowPlaying) { if (showNowPlaying) sheetOffset.snapTo(0f) }
    val sheetOpen by animateFloatAsState(if (showNowPlaying && !inPip) 1f else 0f, label = "sheet-open")
    val recede = if (reduceMotion) 0f else sheetOpen * (1f - (sheetOffset.value / sheetHeightPx).coerceIn(0f, 1f))
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    CompositionLocalProvider(LocalNavigator provides navigator) {
        AddToPlaylistHost {
            SharedTransitionLayout(Modifier.fillMaxSize().background(Color.Black)) {
                val sharedScope = this
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Em PiP a janela é pequena e mostra só o vídeo: nunca usa o layout largo
                    val wide = maxWidth >= WideLayoutMinWidth && !inPip
                    val contentStart = if (wide) RailWidth + RailMargin * 2 else 0.dp

                    // Tudo o que está por baixo do vidro (fundo + conteúdo) é a fonte do blur
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 1f - 0.06f * recede
                                scaleX = s; scaleY = s
                                shape = RoundedCornerShape(28.dp * recede)
                                clip = recede > 0f
                            }
                            .background(AppColors.Bg)
                            .hazeSource(hazeState)
                    ) {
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
                                    NavHost(navigator) { route -> RouteContent(route, navigator) }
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
                                        onTogglePlay = playback::togglePlayPause,
                                    )
                                }
                            }
                        }

                        if (wide) {
                            GlassGroup(
                                hazeState = hazeState,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .systemBarsPadding()
                                    .padding(start = RailMargin),
                            ) {
                                NavRail(current = navigator.tab, reduceMotion = reduceMotion, onSelect = navigator::selectTab)
                            }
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
                            // Mini player, abas e pesquisa são vidros vizinhos: um só grupo, uma só passagem de blur
                            GlassGroup(
                                hazeState = hazeState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .onSizeChanged { barsHeight = with(density) { it.height.toDp() } },
                            ) {
                                Column {
                                    miniPlayer(Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp))
                                    TabBar(current = navigator.tab, reduceMotion = reduceMotion, onSelect = navigator::selectTab)
                                }
                            }
                        }
                    }

                    // A app recua e escurece por trás da sheet
                    if (recede > 0f) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f * recede)))
                    }

                    // Now Playing expande a partir do mini player (a capa cresce até ao lugar final)
                    AnimatedVisibility(
                        visible = showNowPlaying && !inPip,
                        enter = if (reduceMotion) EnterTransition.None else fadeIn() + slideInVertically { it / 4 },
                        exit = if (reduceMotion) ExitTransition.None else fadeOut() + slideOutVertically { it / 4 },
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(top = statusTop + 10.dp)
                                .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                .graphicsLayer { translationY = sheetOffset.value }
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                .draggable(
                                    orientation = Orientation.Vertical,
                                    state = rememberDraggableState { delta ->
                                        scope.launch { sheetOffset.snapTo((sheetOffset.value + delta).coerceAtLeast(0f)) }
                                    },
                                    onDragStopped = { velocity ->
                                        if (sheetOffset.value > sheetHeightPx * 0.25f || velocity > 1500f) {
                                            showNowPlaying = false
                                        } else {
                                            sheetOffset.animateTo(0f)
                                        }
                                    },
                                )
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
                                artModifier = sharedArt(sharedScope, this@AnimatedVisibility, enabled = !reduceMotion),
                                onTogglePlay = playback::togglePlayPause,
                                onNext = playback::next,
                                onPrevious = playback::previous,
                                onSeek = playback::seekTo,
                                onSelectOutput = playback::selectOutput,
                                onSelectFromQueue = { playback.play(state.queue, it) },
                                onSetTimer = playback::setSleepTimer,
                                onCancelTimer = playback::cancelSleepTimer,
                                onMinimize = { showNowPlaying = false },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Which screen each route shows. */
@Composable
private fun RouteContent(route: Route, navigator: Navigator) {
    val openSettings = { navigator.push(Route.Settings) }
    when (route) {
        Route.LibraryHome -> LibraryHomeScreen(onOpenSettings = openSettings)
        Route.Playlists -> PlaylistsScreen()
        Route.Artists -> ArtistsScreen()
        Route.Albums -> AlbumsScreen()
        Route.Songs -> SongsScreen()
        is Route.Artist -> ArtistScreen(route.name)
        is Route.Album -> AlbumScreen(route.name)
        is Route.Playlist -> PlaylistScreen(route.id)
        Route.DiscoverHome -> DiscoverScreen(onOpenSettings = openSettings)
        Route.SearchHome -> SearchScreen()
        Route.Settings -> SettingsScreen()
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
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.pause else R.string.play),
                    tint = AppColors.TextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

/**
 * iOS 26 tab bar: the section tabs share one glass capsule; Search sits
 * apart in its own glass circle at the trailing end.
 */
@Composable
private fun GlassGroupScope.TabBar(current: AppTab, reduceMotion: Boolean, onSelect: (AppTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GlassPiece(key = "tab-bar", cornerRadius = null, modifier = Modifier.weight(1f).height(TabBarHeight)) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(AppTab.LIBRARY, AppTab.DISCOVER).forEach { tab ->
                    TabItem(tab, active = tab == current, reduceMotion = reduceMotion, onSelect = onSelect, modifier = Modifier.weight(1f))
                }
            }
        }
        GlassPiece(key = "search-tab", cornerRadius = null, modifier = Modifier.size(TabBarHeight)) {
            TabItem(AppTab.SEARCH, active = current == AppTab.SEARCH, reduceMotion = reduceMotion, onSelect = onSelect, modifier = Modifier.fillMaxSize(), showLabel = false)
        }
    }
}

/** Side rail for wide screens — same tabs, same behaviour, vertical glass capsule. */
@Composable
private fun GlassGroupScope.NavRail(current: AppTab, reduceMotion: Boolean, onSelect: (AppTab) -> Unit) {
    GlassPiece(key = "nav-rail", cornerRadius = null, modifier = Modifier.width(RailWidth)) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppTab.entries.forEach { tab ->
                TabItem(
                    tab,
                    active = tab == current,
                    reduceMotion = reduceMotion,
                    onSelect = onSelect,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: AppTab,
    active: Boolean,
    reduceMotion: Boolean,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier,
    showLabel: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val label = stringResource(tab.labelRes)
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(pressScaleModifier(interactionSource, reduceMotion))
            .selectable(
                selected = active,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
            ) { onSelect(tab) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Selecionado = contraste máximo, não cor de destaque (o âmbar fica para a ação principal)
        Icon(
            imageVector = tab.icon,
            contentDescription = if (showLabel) null else label,
            tint = if (active) AppColors.TextPrimary else AppColors.Muted,
            modifier = Modifier.size(26.dp)
        )
        if (showLabel) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) AppColors.TextPrimary else AppColors.Muted,
                maxLines = 1,
            )
        }
    }
}
