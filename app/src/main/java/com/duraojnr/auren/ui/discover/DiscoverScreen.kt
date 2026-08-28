package com.duraojnr.auren.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 44.dp, bottom = 12.dp)) {
            Text(stringResource(R.string.channel_label), color = AppColors.MutedDim, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(stringResource(R.string.nav_discover), color = AppColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        if (state.missingApiKey) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(stringResource(R.string.discover_missing_api_key), color = AppColors.MutedDim, fontSize = 12.sp)
            }
            return
        }

        if (state.selectedVideoId != null) {
            YouTubeVideoPlayer(
                videoId = state.selectedVideoId!!,
                onError = { viewModel.setPlaybackError() },
                onEnded = { viewModel.onVideoEnded() },
            )
            if (state.playbackError) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.discover_video_unavailable), color = AppColors.MutedDim, fontSize = 12.sp)
                }
            }
            state.currentVideo?.let { current ->
                Text(
                    current.title,
                    color = AppColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "⏮",
                        color = if (state.currentIndex > 0) AppColors.TextPrimary else AppColors.MutedDim,
                        fontSize = 18.sp,
                        modifier = Modifier.clickable(enabled = state.currentIndex > 0) { viewModel.previous() },
                    )
                    Text(
                        "⏭",
                        color = if (state.currentIndex < state.queue.lastIndex) AppColors.TextPrimary else AppColors.MutedDim,
                        fontSize = 18.sp,
                        modifier = Modifier.clickable(enabled = state.currentIndex < state.queue.lastIndex) { viewModel.next() },
                    )
                }
                GlassCard(cornerRadius = 10.dp) {
                    Text(
                        stringResource(R.string.discover_close_video),
                        color = AppColors.Signal,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { viewModel.closeVideo() }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            cornerRadius = 14.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("⌕", color = AppColors.MutedDim, fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.TextPrimary, fontSize = 13.sp),
                    modifier = Modifier.weight(1f),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { viewModel.search() }),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    decorationBox = { inner ->
                        if (state.query.isEmpty()) Text(stringResource(R.string.search_placeholder), color = AppColors.MutedDim, fontSize = 13.sp)
                        inner()
                    },
                )
                Text(
                    "⏎",
                    color = AppColors.Signal,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { viewModel.search() },
                )
            }
        }

        if (state.isLoading) {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.Signal)
            }
        }

        if (state.results.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                Box(
                    modifier = Modifier.background(AppColors.Signal, RoundedCornerShape(10.dp))
                        .clickable { viewModel.playCollection(state.results, 0) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.play_all), color = Color(0xFF161206), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(state.results) { index, result ->
                VideoResultRow(result, onClick = { viewModel.playCollection(state.results, index) })
            }
        }
    }
}

@Composable
private fun VideoResultRow(result: YouTubeVideoResult, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        AsyncImage(
            model = result.thumbnailUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(AppColors.SurfaceRaised, RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.height(6.dp))
        Text(result.title, color = AppColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        Spacer(Modifier.height(2.dp))
        Text(result.channelTitle, color = AppColors.MutedDim, fontSize = 11.5.sp)
    }
}