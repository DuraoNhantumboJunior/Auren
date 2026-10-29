package com.duraojnr.auren.feature.discover

import android.icu.text.CompactDecimalFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.duraojnr.auren.R
import com.duraojnr.auren.data.YouTubeVideoResult
import com.duraojnr.auren.ui.designsystem.PrimaryButton
import com.duraojnr.auren.ui.designsystem.SelectChip
import com.duraojnr.auren.ui.designsystem.floatingListPadding
import com.duraojnr.auren.ui.designsystem.LargeTitle
import com.duraojnr.auren.ui.designsystem.ScreenScaffold
import com.duraojnr.auren.ui.designsystem.SettingsAction
import com.duraojnr.auren.ui.designsystem.rememberCollapsed
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun DiscoverScreen(
    modifier: Modifier = Modifier,
    viewModel: DiscoverViewModel = viewModel(),
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val videoId = state.selectedVideoId

    if (videoId != null) {
        WatchPage(state = state, videoId = videoId, viewModel = viewModel, modifier = modifier)
    } else {
        Feed(state = state, viewModel = viewModel, onOpenSettings = onOpenSettings, modifier = modifier)
    }
}

// --- Feed (página inicial: em alta + géneros) ---

@Composable
private fun Feed(
    state: DiscoverUiState,
    viewModel: DiscoverViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.source) { listState.scrollToItem(0) }

    // Scroll infinito: pede a página seguinte quando faltam poucos vídeos
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, state.results.size) { if (nearEnd) viewModel.loadMore() }

    val title = stringResource(R.string.nav_discover)
    ScreenScaffold(
        title = title,
        collapsed = rememberCollapsed(listState),
        modifier = modifier,
        actions = { SettingsAction(onOpenSettings) },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = floatingListPadding(horizontal = 0.dp, top = padding.calculateTopPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "large-title") { LargeTitle(title, modifier = Modifier.padding(horizontal = 16.dp)) }

            if (state.missingApiKey) {
                item {
                    Text(
                        text = stringResource(R.string.discover_missing_api_key),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Muted,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                return@LazyColumn
            }

            item(key = "genres") { GenreChips(source = state.source, onSelect = viewModel::selectChip) }

            when {
                state.isLoading -> item(key = "skeleton") { SkeletonFeed() }
                state.loadError -> item(key = "error") {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.discover_load_error), style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(text = stringResource(R.string.retry), onClick = viewModel::retry)
                    }
                }
                state.results.isEmpty() -> item(key = "empty") {
                    val query = (state.source as? FeedSource.Search)?.query.orEmpty()
                    Text(
                        stringResource(R.string.discover_no_results, query),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Muted,
                        modifier = Modifier.padding(32.dp),
                    )
                }
                else -> {
                    items(state.results.size, key = { state.results[it].videoId }) { index ->
                        VideoCard(video = state.results[index], onClick = { viewModel.playCollection(state.results, index) })
                    }
                    if (state.isLoadingMore) {
                        item(key = "loading-more") {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.Signal, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Chips de topo como no YouTube: "Em alta" + géneros (pesquisas rápidas). */
@Composable
private fun GenreChips(source: FeedSource, onSelect: (String?) -> Unit) {
    val genres = stringArrayResource(R.array.discover_genres)
    val trendingLabel = stringResource(R.string.discover_trending)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            SelectChip(label = trendingLabel, selected = source == FeedSource.Trending, onClick = { onSelect(null) })
        }
        items(genres.toList()) { genre ->
            val selected = source is FeedSource.Search && source.fromChip && source.query == genre
            SelectChip(label = genre, selected = selected, onClick = { onSelect(genre) })
        }
    }
}

/**
 * Cartão no estilo do feed do YouTube: miniatura 16:9 com a duração no canto,
 * avatar do canal, título em até 2 linhas e "canal · visualizações · há X".
 */
@Composable
internal fun VideoCard(video: YouTubeVideoResult, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(AppColors.SurfaceRaised)
            )
            video.durationText?.let { duration ->
                Text(
                    text = duration,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.8f), MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            ChannelAvatar(video, size = 36)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = videoMeta(video, includeChannel = true),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChannelAvatar(video: YouTubeVideoResult, size: Int) {
    val url = video.channelAvatarUrl
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size.dp).clip(CircleShape).background(AppColors.SurfaceRaised),
        )
    } else {
        Box(
            modifier = Modifier.size(size.dp).clip(CircleShape).background(AppColors.SurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Text(video.channelTitle.take(1).uppercase(), style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary)
        }
    }
}

/** "Canal · 1,2 M visualizações · há 3 dias" — omite o que a API não devolveu. */
@Composable
private fun videoMeta(video: YouTubeVideoResult, includeChannel: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    val views = video.viewCount?.let { count ->
        val compact = CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT).format(count)
        stringResource(R.string.discover_views, compact)
    }
    val age = video.publishedAt?.let {
        DateUtils.getRelativeTimeSpanString(it.toEpochMilli(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    }
    return listOfNotNull(video.channelTitle.takeIf { includeChannel }, views, age).joinToString(" · ")
}

@Composable
private fun SkeletonFeed() {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(AppColors.SurfaceRaised))
            Row(Modifier.padding(horizontal = 12.dp)) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(AppColors.SurfaceRaised))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth(0.9f).height(14.dp).background(AppColors.SurfaceRaised, MaterialTheme.shapes.extraSmall))
                    Box(Modifier.fillMaxWidth(0.6f).height(12.dp).background(AppColors.SurfaceRaised, MaterialTheme.shapes.extraSmall))
                }
            }
        }
    }
}

// --- Página de visualização (player + detalhes + a seguir) ---

@Composable
private fun WatchPage(
    state: DiscoverUiState,
    videoId: String,
    viewModel: DiscoverViewModel,
    modifier: Modifier,
) {
    val inPip by VideoPlaybackState.isInPip

    BackHandler(enabled = !inPip) { viewModel.closeVideo() }

    // PiP só é oferecido enquanto há um vídeo visível a tocar neste ecrã
    LaunchedEffect(state.playbackError) { VideoPlaybackState.isActive.value = !state.playbackError }
    DisposableEffect(Unit) { onDispose { VideoPlaybackState.isActive.value = false } }

    Column(modifier.fillMaxSize().background(if (inPip) Color.Black else AppColors.Bg)) {
        // O player é sempre o primeiro elemento: ao entrar/sair de PiP a sua
        // posição na composição não muda, por isso o vídeo não recomeça.
        Box(
            Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .then(if (inPip) Modifier.fillMaxSize() else Modifier.statusBarsPadding()),
            contentAlignment = Alignment.Center,
        ) {
            // Ecrã deitado/largo: o vídeo 16:9 nunca passa de ~60% da altura,
            // para o título e "A seguir" continuarem visíveis
            val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
            val maxPlayerWidth = windowHeight * 0.6f * (16f / 9f)
            YouTubeVideoPlayer(
                videoId = videoId,
                modifier = Modifier.widthIn(max = if (inPip) Dp.Infinity else maxPlayerWidth),
                onError = { viewModel.setPlaybackError() },
                onEnded = { viewModel.onVideoEnded() },
            )
        }

        if (!inPip) {
            WatchDetails(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun WatchDetails(state: DiscoverUiState, viewModel: DiscoverViewModel) {
    val current = state.currentVideo ?: return
    LazyColumn(contentPadding = floatingListPadding(horizontal = 0.dp, top = 0.dp)) {
        if (state.playbackError) {
            item {
                Column(Modifier.fillMaxWidth().background(AppColors.SurfaceRaised).padding(16.dp)) {
                    Text(
                        stringResource(R.string.discover_video_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextPrimary,
                    )
                    if (state.upNext.isNotEmpty()) {
                        TextButton(onClick = viewModel::next) {
                            Text(stringResource(R.string.next_track), style = MaterialTheme.typography.labelLarge, color = AppColors.TextPrimary)
                        }
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f).padding(top = 4.dp)) {
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    val meta = videoMeta(current, includeChannel = false)
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = AppColors.Muted)
                    }
                }
                IconButton(onClick = viewModel::closeVideo) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.discover_close_video), tint = AppColors.Muted)
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChannelAvatar(current, size = 40)
                Spacer(Modifier.width(12.dp))
                Text(
                    current.channelTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HorizontalDivider(color = AppColors.Line)
        }

        if (state.upNext.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.up_next_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.padding(16.dp).semantics { heading() },
                )
            }
            items(state.upNext, key = { it.videoId }) { video ->
                VideoCard(video = video, onClick = { viewModel.playFromQueue(video) })
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
