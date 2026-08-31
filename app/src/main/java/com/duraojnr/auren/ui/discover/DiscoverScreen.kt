package com.duraojnr.auren.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.duraojnr.auren.R
import com.duraojnr.auren.data.YouTubeVideoResult
import com.duraojnr.auren.ui.components.GlassCard
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun DiscoverScreen(modifier: Modifier = Modifier, viewModel: DiscoverViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize().background(AppColors.Bg)) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 44.dp, bottom = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.channel_label).uppercase(),
                color = AppColors.MutedDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Text(
                text = stringResource(R.string.nav_discover),
                color = AppColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.missingApiKey) {
            GlassCard(
                cornerRadius = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.discover_missing_api_key),
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
            return
        }

        // Leitor Ativo do YouTube com Painel Glassmorphism
        if (state.selectedVideoId != null) {
            GlassCard(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    YouTubeVideoPlayer(
                        videoId = state.selectedVideoId!!,
                        onError = { viewModel.setPlaybackError() },
                        onEnded = { viewModel.onVideoEnded() },
                    )

                    if (state.playbackError) {
                        Text(
                            text = stringResource(R.string.discover_video_unavailable),
                            color = AppColors.Signal,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    state.currentVideo?.let { current ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = current.title,
                            color = AppColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = if (state.currentIndex > 0) AppColors.TextPrimary else AppColors.MutedDim,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable(enabled = state.currentIndex > 0) { viewModel.previous() }
                            )
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = if (state.currentIndex < state.queue.lastIndex) AppColors.TextPrimary else AppColors.MutedDim,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable(enabled = state.currentIndex < state.queue.lastIndex) { viewModel.next() }
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = AppColors.Signal,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.closeVideo() }
                        )
                    }
                }
            }
        }

        // Barra de Pesquisa Glassmorphism Estilo iOS
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            cornerRadius = 16.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = AppColors.MutedDim,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = AppColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    modifier = Modifier.weight(1f),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    decorationBox = { inner ->
                        if (state.query.isEmpty()) {
                            Text(stringResource(R.string.search_placeholder), color = AppColors.MutedDim, fontSize = 14.sp)
                        }
                        inner()
                    },
                )
                if (state.query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = AppColors.MutedDim,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { viewModel.setQuery("") }
                    )
                }
            }
        }

        if (state.isLoading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.Signal, strokeWidth = 3.dp)
            }
        }

        if (state.results.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.Signal)
                        .clickable { viewModel.playCollection(state.results, 0) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play All",
                            tint = Color(0xFF161206),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.play_all),
                            color = Color(0xFF161206),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(state.results) { index, result ->
                VideoResultRow(result, onClick = { viewModel.playCollection(state.results, index) })
            }
        }
    }
}

@Composable
private fun VideoResultRow(result: YouTubeVideoResult, onClick: () -> Unit) {
    GlassCard(
        cornerRadius = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(10.dp)) {
            AsyncImage(
                model = result.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.SurfaceRaised),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = result.title,
                color = AppColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = result.channelTitle,
                color = AppColors.MutedDim,
                fontSize = 12.sp
            )
        }
    }
}