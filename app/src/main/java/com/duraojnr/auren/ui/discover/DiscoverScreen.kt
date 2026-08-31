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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.duraojnr.auren.R
import com.duraojnr.auren.data.YouTubeVideoResult
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun DiscoverScreen(
    modifier: Modifier = Modifier,
    viewModel: DiscoverViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        // --- 1. LEITOR FIXO ESTILO YOUTUBE (Quando um vídeo está a tocar) ---
        if (state.selectedVideoId != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
            ) {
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
                        modifier = Modifier.padding(8.dp)
                    )
                }

                state.currentVideo?.let { current ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.title,
                                color = AppColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = current.channelTitle,
                                color = AppColors.MutedDim,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar leitor",
                            tint = AppColors.Muted,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.closeVideo() }
                        )
                    }
                }
            }
        }

        // --- 2. CABEÇALHO E BARRA DE PESQUISA ESTILO YOUTUBE ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Caixa de Pesquisa do YouTube (fundo discreto, sem bordas redondas excessivas)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(AppColors.SurfaceRaised)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Pesquisar",
                    tint = AppColors.MutedDim,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    modifier = Modifier.weight(1f),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    decorationBox = { inner ->
                        if (state.query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = AppColors.MutedDim,
                                fontSize = 14.sp
                            )
                        }
                        inner()
                    }
                )
                if (state.query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Limpar",
                        tint = AppColors.MutedDim,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { viewModel.setQuery("") }
                    )
                }
            }
        }

        if (state.missingApiKey) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.discover_missing_api_key),
                    color = AppColors.Muted,
                    fontSize = 13.sp
                )
            }
            return
        }

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppColors.Signal, strokeWidth = 3.dp)
            }
        }

        // --- 3. LISTA DE RESULTADOS (FEEDS NO ESTILO YOUTUBE MOBILE) ---
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(state.results) { index, result ->
                YouTubeVideoRow(
                    result = result,
                    onClick = { viewModel.playCollection(state.results, index) }
                )
            }
        }
    }
}

/**
 * Componente visual idêntico ao feed/resultados de pesquisa do aplicativo nativo do YouTube:
 * Thumbnail com Proporção 16:9, Avatar do Canal, Título em até 2 linhas e Informações do Canal.
 */
@Composable
private fun YouTubeVideoRow(
    result: YouTubeVideoResult,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        // Thumbnail em destaque (16:9)
        AsyncImage(
            model = result.thumbnailUrl,
            contentDescription = result.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(AppColors.SurfaceRaised)
        )

        // Detalhes do vídeo estilo YouTube (Avatar + Título + Canal + Menu de Opções)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Foto/Avatar do Canal (Iniciais ou ícone preenchido)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AppColors.SurfaceRaised),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = result.channelTitle.take(1).uppercase(),
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(12.dp))

            // Título e Nome do Canal
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.title,
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${result.channelTitle} • YouTube",
                    color = AppColors.MutedDim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Ícone de opções (três pontos) típico do YouTube
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Opções",
                tint = AppColors.MutedDim,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp)
            )
        }
    }
}